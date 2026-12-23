package org.kylepitcock.legacyconnector.loader.fabric;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.Attributes;
import java.util.jar.Manifest;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;
import org.kylepitcock.legacyconnector.loader.ArchiveBudget;
import org.kylepitcock.legacyconnector.loader.ArchivePaths;
import org.kylepitcock.legacyconnector.loader.LegacyJar;
import org.kylepitcock.legacyconnector.loader.LegacyModDecl;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;
import org.kylepitcock.legacyconnector.loader.shim.ClassInfo;
import org.kylepitcock.legacyconnector.loader.shim.ShimIndex;
import org.kylepitcock.legacyconnector.loader.transform.Forge1201Transformer;
import org.kylepitcock.legacyconnector.loader.transform.LegacyJarTransformer;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;

/**
 * Translates Fabric mods of Minecraft 1.20.1 into Fabric mods of 1.21.1 that Sinytra Connector loads (docs/wiki/Fabric-1.20.1.md): the name step
 * ({@link FabricNames}), the Minecraft part of the 1.20.1 forward stage with the Fabric API rows in front ({@code ForwardStage.F_1201}), and the metadata
 * for the host version. The result keeps Mojang names: Connector renames intermediary names only, so everything else in it passes untouched.
 * <p>
 * The jars given to {@link #add} are one set, translated against each other. Nested jars are units of their own and go back to their place.
 */
public final class FabricTranslator {
    /** The empty refmap every mixin config names: Connector resolves the annotation strings itself for a config without one. */
    static final String REFMAP = "legacyconnector-empty.refmap.json";
    private static final String AT = "META-INF/accesstransformer.cfg";
    /** Jars in jars in jars, as deep as the 1.20.1 lane looks. */
    private static final int MAX_DEPTH = 3;
    /** One entry and one jar with all that is nested in it, unpacked: held in memory here, so less than the loader allows for unpacking to disk. */
    private static final long MAX_ENTRY = 256L << 20, MAX_JAR = 1L << 30;

    /** One jar (or nested jar) of the set. */
    private static final class Unit {
        String file;
        Path named;
        FabricMetadata meta;
        /** Bytes of a nested jar that has nothing of Minecraft in it and stays as it is; null otherwise. */
        byte[] unchanged;
        boolean usesMinecraft;
        final Map<String, Unit> nested = new LinkedHashMap<>();
        final Set<String> classes = new LinkedHashSet<>();
        List<ClassInfo> scan = List.of();
        /** Lines for the report, from reading the jar. */
        final List<String> report = new ArrayList<>();
    }

    public static final class Result {
        public final String file;
        public final Path output;
        public final List<LegacyJarTransformer.Result> units = new ArrayList<>();
        /** Why the jar was not translated ({@link #output} does not exist then); null when it was. */
        public Exception failure;
        /** What the player should know: nested jars left out. */
        public final List<String> report = new ArrayList<>();

        Result(String file, Path output) {
            this.file = file;
            this.output = output;
        }
    }

    private final ShimIndex shim;
    private final Path work;
    private final FabricNameTable table;
    private final List<Unit> units = new ArrayList<>();
    private final Map<Path, Unit> tops = new LinkedHashMap<>();
    private Map<String, ClassInfo> platform = Map.of();
    private int counter;

    /** @param work an empty folder for intermediate jars, the caller's to delete */
    public FabricTranslator(ShimIndex shim, Path work) {
        this(shim, work, FabricNameTable.get("1.20.1"));
    }

    FabricTranslator(ShimIndex shim, Path work, FabricNameTable table) {
        this.table = table;
        if (!table.available()) throw new IllegalStateException("This build has no intermediary names of Minecraft 1.20.1 (" + FabricNameTable.resource("1.20.1") + ")");
        this.shim = shim;
        this.work = work;
    }

    /** Classes of the installed Fabric API and other native mods whose mixins add members to Minecraft classes. */
    public FabricTranslator platform(Map<String, ClassInfo> classes) {
        this.platform = classes;
        return this;
    }

    /** Reads a jar into the set and runs the name step on it. A jar that cannot be read (or is larger than the limits) leaves nothing in the set. */
    public void add(Path jar) throws IOException {
        add(jar, new ArchiveBudget(MAX_ENTRY, MAX_JAR));
    }

    void add(Path jar, ArchiveBudget budget) throws IOException {
        int before = units.size();
        try {
            byte[] data;
            try (InputStream in = Files.newInputStream(jar)) {
                data = budget.read(in);
            }
            tops.put(jar, unit(jar.getFileName().toString(), data, read(data, budget), 0, budget));
        } catch (IOException | RuntimeException e) {
            units.subList(before, units.size()).clear();
            throw e;
        }
    }

    /** @param file a plain file name */
    private Unit unit(String file, byte[] data, Map<String, byte[]> entries, int depth, ArchiveBudget budget) throws IOException {
        Unit u = new Unit();
        u.file = file;
        byte[] json = entries.remove(FabricMetadata.FILE);
        u.meta = json == null ? null : FabricMetadata.parse(json);
        FabricNames names = new FabricNames(table);
        List<String> access = new ArrayList<>();
        Map<String, byte[]> out = new LinkedHashMap<>();
        if (u.meta != null) {
            for (String path : u.meta.nested()) {
                byte[] inner = entries.remove(path);
                String name = ArchivePaths.plainArchiveName(path);
                String why = name == null ? "not a usable file name" : inner == null ? "not in the jar" : depth == MAX_DEPTH ? "nested too deep" : null;
                if (why != null) {
                    u.meta.removeNested(path);
                    u.report.add("the nested jar " + path.replaceAll("\\p{Cntrl}", "?") + " is left out: " + why);
                    continue;
                }
                Map<String, byte[]> content = read(inner, budget);
                if (fabricApiModule(content.keySet())) {
                    u.meta.removeNested(path); // the installed Forgified Fabric API is the API
                    continue;
                }
                u.nested.put(path, unit(name, inner, content, depth + 1, budget));
            }
            for (String config : u.meta.mixins()) {
                JsonObject c = json(entries.get(config));
                if (c == null || !c.has("refmap")) continue;
                JsonObject refmap = json(entries.get(c.get("refmap").getAsString()));
                if (refmap != null) names.addRefmap(refmap);
            }
            String widener = u.meta.accessWidener();
            if (widener != null && entries.get(widener) != null) access = names.accessWidener(new String(entries.remove(widener), StandardCharsets.UTF_8));
        }
        for (var e : entries.entrySet()) {
            String name = e.getKey();
            byte[] value = e.getValue();
            if (signature(name)) continue;
            if (name.endsWith(".class") && !name.startsWith("META-INF/")) {
                u.classes.add(name.substring(0, name.length() - 6));
                if (!u.usesMinecraft && new String(value, StandardCharsets.ISO_8859_1).contains("net/minecraft/")) u.usesMinecraft = true;
                try {
                    value = names.renameClass(value);
                } catch (RuntimeException broken) {
                    // left as it is: the transformer reports a class it cannot read
                }
            }
            out.put(name, value);
        }
        if (!access.isEmpty()) out.put(AT, (String.join("\n", access) + "\n").getBytes(StandardCharsets.UTF_8));
        if (!u.usesMinecraft && u.nested.isEmpty() && access.isEmpty()) u.unchanged = data;
        // a folder of its own: the file name goes into the translation's provenance, and nested jars of two mods may share one
        u.named = ArchivePaths.child(Files.createDirectories(work.resolve("unit" + counter++)), u.file);
        if (u.named == null) throw new IOException("not a usable file name: " + u.file);
        Files.write(u.named, zip(out));
        units.add(u);
        return u;
    }

    /** Translates the set; one output jar per added jar, under its own file name. */
    public List<Result> translate(Path outputDir) throws IOException {
        Files.createDirectories(outputDir);
        for (Unit u : units) if (u.unchanged == null) u.scan = transformer().scan(legacyJar(u));
        List<Result> out = new ArrayList<>();
        for (var top : tops.entrySet()) {
            Result r = new Result(top.getValue().file, outputDir.resolve(top.getValue().file));
            out.add(r);
            try {
                byte[] data = translate(top.getValue(), r);
                Path tmp = r.output.resolveSibling(r.output.getFileName() + ".tmp");
                Files.write(tmp, data);
                Files.move(tmp, r.output, StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException | RuntimeException e) {
                r.failure = e;
            }
        }
        return out;
    }

    private Forge1201Transformer transformer() {
        return new Forge1201Transformer(shim).source("fabric-1.20.1");
    }

    private byte[] translate(Unit u, Result result) throws IOException {
        result.report.addAll(u.report);
        Map<String, byte[]> out;
        if (u.unchanged != null) out = read(u.unchanged);
        else {
            Map<String, ClassInfo> peers = new HashMap<>(platform);
            for (Unit other : units) if (other != u) for (ClassInfo c : other.scan) if (!u.classes.contains(c.name)) peers.putIfAbsent(c.name, c);
            Path translated = Files.createDirectories(u.named.resolveSibling("out")).resolve("translated.jar");
            LegacyJarTransformer.Result unit = transformer().transform(legacyJar(u), translated, peers);
            result.units.add(unit);
            out = read(Files.readAllBytes(translated));
            Files.delete(translated);
            out.remove("META-INF/neoforge.mods.toml"); // Connector writes it from fabric.mod.json, and skips a jar that has one
            out.remove("META-INF/mods.toml");
            for (var e : out.entrySet()) if (e.getKey().endsWith(".class")) e.setValue(forConnector(e.getValue(), u.classes, unit.notes));
            if (u.meta != null) mixinConfigs(u.meta, out);
            manifest(out);
        }
        for (var n : u.nested.entrySet()) out.put(n.getKey(), translate(n.getValue(), result));
        if (u.meta != null) out.put(FabricMetadata.FILE, u.meta.hosted());
        return zip(out);
    }

    private static void mixinConfigs(FabricMetadata meta, Map<String, byte[]> out) {
        boolean any = false;
        for (String config : meta.mixins()) {
            JsonObject c = json(out.get(config));
            if (c == null) continue;
            c.addProperty("refmap", REFMAP);
            out.put(config, c.toString().getBytes(StandardCharsets.UTF_8));
            any = true;
        }
        if (any) out.put(REFMAP, "{\"mappings\":{},\"data\":{}}".getBytes(StandardCharsets.UTF_8));
    }

    /** Connector's own marks must not be in the jar, nor FML's module type; the rest of the manifest (provenance included) stays. */
    private static void manifest(Map<String, byte[]> out) throws IOException {
        byte[] data = out.get("META-INF/MANIFEST.MF");
        Manifest m = data == null ? new Manifest() : new Manifest(new ByteArrayInputStream(data));
        Attributes a = m.getMainAttributes();
        a.putIfAbsent(Attributes.Name.MANIFEST_VERSION, "1.0");
        for (String key : new String[] {"FMLModType", "Fabric-Mapping-Namespace", "MixinConfigs"}) a.remove(new Attributes.Name(key));
        ByteArrayOutputStream b = new ByteArrayOutputStream();
        m.write(b);
        out.put("META-INF/MANIFEST.MF", b.toByteArray());
    }

    /**
     * What Connector's mixin step cannot take, off a mixin class. {@code remap = false}: Connector maps such strings itself and loses the ones it does not
     * know; the names are final here. An injector with an injection point class of the mod's own ({@code @At("my.mod.BeforeFoo")}): Connector asks Mixin for
     * the point while mods are still being located, when no mod class can be loaded, and stops the whole launch; the injector is taken off its method.
     */
    static byte[] forConnector(byte[] data, Set<String> own, List<String> notes) {
        String raw = new String(data, StandardCharsets.ISO_8859_1);
        if (!raw.contains("Lorg/spongepowered/asm/mixin/") && !raw.contains("Lcom/llamalad7/mixinextras/")) return data;
        ClassReader reader = new ClassReader(data);
        ClassNode node = new ClassNode();
        reader.accept(node, 0);
        int[] removed = {0};
        dropRemap(node.visibleAnnotations, removed);
        dropRemap(node.invisibleAnnotations, removed);
        for (var f : node.fields) {
            dropRemap(f.visibleAnnotations, removed);
            dropRemap(f.invisibleAnnotations, removed);
        }
        for (var m : node.methods) {
            dropRemap(m.visibleAnnotations, removed);
            dropRemap(m.invisibleAnnotations, removed);
            if (m.visibleAnnotations == null || !m.visibleAnnotations.removeIf(a -> FabricNames.mixinAnnotation(a.desc) && ownPoint(a, own))) continue;
            removed[0]++;
            // a plain method of a mixin may not be static and visible
            m.access = m.access & ~(Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED) | Opcodes.ACC_PRIVATE;
            notes.add("Mixin " + node.name + "." + m.name + ": injection dropped, its injection point is a class of the mod, which Sinytra Connector cannot load"
                    + " while it adapts mixins");
        }
        if (removed[0] == 0) return data;
        ClassWriter w = new ClassWriter(0);
        node.accept(w);
        return w.toByteArray();
    }

    /** Whether an {@code @At} in the annotation names a class of the jar as its injection point. */
    private static boolean ownPoint(Object value, Set<String> own) {
        if (value instanceof List<?> l) return l.stream().anyMatch(o -> ownPoint(o, own));
        if (!(value instanceof AnnotationNode a) || a.values == null) return false;
        if (a.desc.equals("Lorg/spongepowered/asm/mixin/injection/At;")) {
            for (int i = 0; i + 1 < a.values.size(); i += 2) {
                // a selector may follow the class: "my.mod.BeforeFoo:FIRST"
                if ("value".equals(a.values.get(i)) && a.values.get(i + 1) instanceof String s && own.contains(s.split(":", 2)[0].replace('.', '/'))) return true;
            }
        }
        return ownPoint(a.values, own);
    }

    private static void dropRemap(List<?> values, int[] removed) {
        if (values == null) return;
        for (Object o : values) {
            if (o instanceof List<?> l) dropRemap(l, removed);
            if (!(o instanceof AnnotationNode a) || a.values == null) continue;
            if (FabricNames.mixinAnnotation(a.desc)) {
                for (int i = 0; i + 1 < a.values.size(); ) {
                    if (!"remap".equals(a.values.get(i))) {
                        i += 2;
                        continue;
                    }
                    a.values.subList(i, i + 2).clear();
                    removed[0]++;
                }
            }
            dropRemap(a.values, removed);
        }
    }

    private static LegacyJar legacyJar(Unit u) {
        LegacyJar jar = new LegacyJar(u.named);
        jar.version = LegacyVersion.V1_20_1;
        LegacyModDecl mod = new LegacyModDecl();
        mod.legacyId = u.meta == null ? u.file.replaceAll("[^A-Za-z0-9]+", "_").toLowerCase(java.util.Locale.ROOT) : u.meta.id().replace('-', '_');
        mod.name = u.meta == null ? u.file : u.meta.name();
        mod.version = u.meta == null ? "" : u.meta.version();
        jar.mods.add(mod);
        return jar;
    }

    /** A module of Fabric API itself nested in a mod: its classes sit in Fabric API's packages (a library that only calls itself fabric-... does not). */
    private static boolean fabricApiModule(Set<String> entries) {
        List<String> classes = entries.stream().filter(n -> n.endsWith(".class") && !n.startsWith("META-INF/")).toList();
        return !classes.isEmpty() && classes.stream().allMatch(n -> n.startsWith("net/fabricmc/fabric/"));
    }

    private static boolean signature(String name) {
        return name.startsWith("META-INF/") && (name.endsWith(".SF") || name.endsWith(".RSA") || name.endsWith(".DSA") || name.endsWith(".EC"));
    }

    private static JsonObject json(byte[] data) {
        if (data == null) return null;
        try {
            return JsonParser.parseString(new String(data, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (RuntimeException e) {
            return null;
        }
    }

    static Map<String, byte[]> read(byte[] jar) throws IOException {
        return read(jar, new ArchiveBudget(MAX_ENTRY, MAX_JAR));
    }

    /** The files of a jar; an entry whose name leads out of it is left out. */
    private static Map<String, byte[]> read(byte[] jar, ArchiveBudget budget) throws IOException {
        Map<String, byte[]> out = new LinkedHashMap<>();
        try (ZipInputStream in = new ZipInputStream(new ByteArrayInputStream(jar))) {
            for (ZipEntry e; (e = in.getNextEntry()) != null; ) {
                if (!e.isDirectory() && ArchivePaths.staysInside(e.getName())) out.put(e.getName(), budget.read(in));
            }
        }
        return out;
    }

    static byte[] zip(Map<String, byte[]> entries) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream out = new ZipOutputStream(bytes)) {
            // the manifest first, where JarInputStream looks for it
            byte[] manifest = entries.get("META-INF/MANIFEST.MF");
            if (manifest != null) put(out, "META-INF/MANIFEST.MF", manifest);
            for (var e : entries.entrySet()) if (!e.getKey().equals("META-INF/MANIFEST.MF")) put(out, e.getKey(), e.getValue());
        }
        return bytes.toByteArray();
    }

    private static void put(ZipOutputStream out, String name, byte[] data) throws IOException {
        ZipEntry e = new ZipEntry(name);
        e.setTime(0);
        out.putNextEntry(e);
        out.write(data);
        out.closeEntry();
    }
}
