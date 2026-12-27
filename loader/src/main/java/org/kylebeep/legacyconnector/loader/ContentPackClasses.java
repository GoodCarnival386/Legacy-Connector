package org.kylebeep.legacyconnector.loader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The classes in the content packs of a mod that puts them on the class path itself. Such a mod reads the archives in a folder of its own beside
 * {@code mods/}, hands each to {@code URLClassLoader.addURL} by reflection and then finds the packs' classes (vehicle and gun models) with
 * {@code Class.forName}. The classes are legacy code nothing translates, and today's class loader takes no further files. So the mod is translated
 * together with the classes of the packs that lie there when the game starts, as one jar under {@code .legacyconnector/contentpacks/}: they see each
 * other as on the old class path, and the translation cache follows the merged jar's bytes, so a pack that came, went or changed its classes translates
 * the mod again and nothing else does. The packs are only read; their other files are the mod's business (it adds the packs to the game's resources).
 *
 * <p>Recognised by what the mod does, never by its name: a class that asks {@code URLClassLoader} for {@code addURL} by reflection, and a constant in
 * its code that names a folder of the game directory in which such archives lie. The runtime's half is {@code compat.jdk.GameClassPath}.
 */
final class ContentPackClasses {
    private static final Logger LOG = LoggerFactory.getLogger("Legacy Connector");
    /** Folders of the game directory that hold mods and libraries, never a mod's content packs. */
    private static final Set<String> NOT_PACKS = Set.of("mods", "coremods", "libraries", "versions", "bin", "natives");
    /** Named by the packs' classes, never theirs: the game's and the loaders' packages are the shim's. */
    private static final String[] GAME = {"net/minecraft/", "net/minecraftforge/", "cpw/mods/fml/", "org/kylebeep/legacyconnector/", "legacyconnector", "java/", "javax/"};

    private ContentPackClasses() {}

    /** A folder of packs, by its name as a mod's code writes it ({@code Flan}, {@code config/packs}), and the archives and folders with classes in it. */
    private record PackFolder(String name, List<Path> packs) {}

    /**
     * Replaces each jar of {@code legacy} whose mod adds content packs to the class path by a copy that holds the packs' classes too. Whatever is wrong
     * with a pack costs that pack; the mod is loaded without it.
     */
    static void merge(List<LegacyJar> legacy, Path gameDir) {
        List<Path> merged = new ArrayList<>();
        try {
            // seldom any: a look at the folders spares every other installation the search through its mods' classes
            List<PackFolder> folders = packFolders(gameDir);
            if (!folders.isEmpty()) {
                for (int i = 0; i < legacy.size(); i++) {
                    LegacyJar jar = legacy.get(i);
                    if (!addsToGameClassPath(jar.version)) continue;
                    try {
                        LegacyJar with = merge(jar, folders, gameDir, merged);
                        if (with != null) legacy.set(i, with);
                    } catch (IOException | RuntimeException e) {
                        jar.notes.add("its content packs could not be read, their classes are missing: " + e);
                        LOG.warn("Legacy Connector: the content packs of {} could not be read", jar.fileName(), e);
                    }
                }
            }
        } catch (IOException | RuntimeException e) {
            LOG.warn("Legacy Connector: content packs could not be looked for", e);
        }
        LoaderFlags.CONTENT_PACKS.set(String.join("\n", merged.stream().map(Path::toString).toList()));
    }

    /** Minecraft 1.2.5 to 1.12.2 ran on LaunchWrapper's or the launcher's {@code URLClassLoader}; from 1.13 on there was none to add to. */
    private static boolean addsToGameClassPath(LegacyVersion version) {
        return version != null && (version.family() == LegacyVersion.V1_7_10 || version == LegacyVersion.V1_12_2);
    }

    /** The folders one level below the game directory, and below its {@code config}, that hold archives or folders with class files. */
    private static List<PackFolder> packFolders(Path gameDir) throws IOException {
        List<PackFolder> out = new ArrayList<>();
        for (Path dir : folders(gameDir)) {
            String name = dir.getFileName().toString();
            if (name.startsWith(".") || NOT_PACKS.contains(name.toLowerCase(Locale.ROOT))) continue;
            add(out, name, dir);
            if (name.equals("config")) for (Path sub : folders(dir)) add(out, name + "/" + sub.getFileName(), sub);
        }
        return out;
    }

    private static List<Path> folders(Path dir) throws IOException {
        if (!Files.isDirectory(dir)) return List.of();
        try (Stream<Path> files = Files.list(dir)) {
            return files.filter(Files::isDirectory).sorted().toList();
        }
    }

    private static void add(List<PackFolder> out, String name, Path dir) {
        List<Path> packs;
        try (Stream<Path> files = Files.list(dir)) {
            packs = files.filter(ContentPackClasses::mayHoldClasses)
                    .sorted(Comparator.comparing((Path p) -> p.getFileName().toString().toLowerCase(Locale.ROOT)).thenComparing(Path::toString)).toList();
        } catch (IOException | java.io.UncheckedIOException e) {
            LOG.debug("Legacy Connector: {} could not be listed", dir, e);
            return;
        }
        if (!packs.isEmpty()) out.add(new PackFolder(name, packs));
    }

    /** A damaged archive counts too: its mod's report names it. */
    private static boolean mayHoldClasses(Path pack) {
        String name = pack.getFileName().toString().toLowerCase(Locale.ROOT);
        if (Files.isDirectory(pack)) {
            // exploded packs have their classes in com/... : a folder of anything else (screenshots, worlds) is not searched through
            return !name.startsWith(".") && Stream.of("com", "net", "org").anyMatch(root -> Files.isDirectory(pack.resolve(root)));
        }
        if (!name.endsWith(".zip") && !name.endsWith(".jar")) return false;
        try (ZipFile zip = new ZipFile(pack.toFile())) {
            return zip.stream().anyMatch(e -> e.getName().endsWith(".class"));
        } catch (IOException | RuntimeException e) {
            return true;
        }
    }

    private static LegacyJar merge(LegacyJar jar, List<PackFolder> folders, Path gameDir, List<Path> merged) throws IOException {
        Path original = jar.existing();
        Set<String> named = foldersNamed(original);
        List<PackFolder> own = folders.stream().filter(f -> named.contains(f.name().toLowerCase(Locale.ROOT))).toList();
        if (own.isEmpty()) return null;

        List<String> notes = new ArrayList<>();
        Map<String, byte[]> classes = new TreeMap<>();
        Map<Path, Integer> used = new LinkedHashMap<>();
        Set<String> present = new HashSet<>();
        try (ZipFile zip = new ZipFile(original.toFile())) {
            zip.stream().forEach(e -> present.add(e.getName()));
        }
        for (PackFolder folder : own) {
            for (Path pack : folder.packs()) {
                String label = folder.name() + "/" + pack.getFileName();
                try {
                    Map<String, byte[]> found = new TreeMap<>();
                    String left = read(pack, found);
                    int taken = 0;
                    Set<String> twice = new TreeSet<>();
                    for (var e : found.entrySet()) {
                        // the first one on the class path won: the mod's own, then the packs in their order
                        if (present.contains(e.getKey())) continue;
                        if (classes.putIfAbsent(e.getKey(), e.getValue()) == null) taken++;
                        else if (!java.util.Arrays.equals(classes.get(e.getKey()), e.getValue())) twice.add(e.getKey().substring(0, e.getKey().length() - 6));
                    }
                    used.put(pack.toAbsolutePath().normalize(), taken);
                    if (taken > 0) notes.add("translated with " + taken + " classes of its content pack " + label);
                    if (!twice.isEmpty()) notes.add("content pack " + label + ": " + twice.size() + " classes are in an earlier pack too, which is the one used (" + first(twice) + ")");
                    if (left != null) notes.add("content pack " + label + ": " + left);
                } catch (IOException | RuntimeException e) {
                    notes.add("content pack " + label + " could not be read and is left out: " + e);
                }
            }
        }
        if (classes.isEmpty()) {
            jar.notes.addAll(notes);
            log(jar, notes);
            return null;
        }
        LegacyJar with = LegacyJarInspector.inspect(write(original, classes, gameDir));
        if (with == null || with.version != jar.version || with.sourceVersion != jar.sourceVersion || with.mods.size() != jar.mods.size()) {
            jar.notes.add("its content packs' classes make it look like another mod; it is loaded without them");
            LOG.warn("Legacy Connector: {}: its content packs' classes make it look like another mod; it is loaded without them", jar.fileName());
            return null;
        }
        // the mod asks for its own file, and gets the player's
        with.sourceDir = jar.sourceDir != null ? jar.sourceDir : original;
        with.bundledIn = jar.bundledIn;
        for (String note : jar.notes) if (!with.notes.contains(note)) with.notes.add(note);
        with.notes.addAll(notes);
        merged.addAll(used.keySet());
        log(jar, notes);
        return with;
    }

    private static void log(LegacyJar jar, List<String> notes) {
        for (String note : notes) LOG.info("Legacy Connector: {}: {}", jar.fileName(), note);
    }

    private static String first(Set<String> names) {
        return String.join(", ", names.stream().limit(3).toList()) + (names.size() > 3 ? ", ..." : "");
    }

    /**
     * The usable classes of a pack by entry name; what was left out is said in the answer (null: nothing). Unreadable classes would stop the whole mod's
     * translation, a class under another name than its path was never found, and one with a mod annotation would be taken for another mod of the jar.
     */
    private static String read(Path pack, Map<String, byte[]> out) throws IOException {
        Set<String> bad = new TreeSet<>();
        if (Files.isDirectory(pack)) {
            List<Path> files;
            try (Stream<Path> walk = Files.walk(pack, 16)) {
                files = walk.filter(p -> p.getFileName().toString().endsWith(".class") && Files.isRegularFile(p)).sorted().toList();
            } catch (java.io.UncheckedIOException e) {
                throw e.getCause();
            }
            for (Path file : files) take(pack.relativize(file).toString().replace('\\', '/'), Files.readAllBytes(file), out, bad);
        } else {
            ArchiveBudget budget = ArchiveBudget.inMemory();
            try (ZipFile zip = new ZipFile(pack.toFile())) {
                for (ZipEntry e : zip.stream().filter(e -> !e.isDirectory() && e.getName().endsWith(".class")).map(ZipEntry.class::cast).toList()) {
                    byte[] bytes;
                    try (InputStream in = zip.getInputStream(e)) {
                        bytes = budget.read(in);
                    } catch (ArchiveBudget.LimitException tooLarge) {
                        throw tooLarge;
                    } catch (IOException damaged) {
                        bad.add(e.getName());
                        continue;
                    }
                    take(e.getName(), bytes, out, bad);
                }
            }
        }
        return bad.isEmpty() ? null : bad.size() + " classes cannot be used and are left out (" + first(bad) + ")";
    }

    private static void take(String entry, byte[] bytes, Map<String, byte[]> out, Set<String> bad) {
        for (String game : GAME) if (entry.startsWith(game)) return;
        try {
            ClassNode node = new ClassNode();
            new ClassReader(bytes).accept(node, 0);
            if (!(node.name + ".class").equals(entry) || (node.version & 0xffff) > Opcodes.V1_8 || isMod(node.visibleAnnotations)) bad.add(entry);
            else out.putIfAbsent(entry, bytes);
        } catch (RuntimeException unreadable) {
            bad.add(entry);
        }
    }

    private static boolean isMod(List<AnnotationNode> annotations) {
        return annotations != null && annotations.stream().anyMatch(a -> a.desc.endsWith("/common/Mod;"));
    }

    /**
     * The mod's jar with the classes added, in a folder named after where the jar is, under the jar's own name. The same input gives the same bytes, which
     * is what the translation cache goes by; it is only written when they are new.
     */
    private static Path write(Path original, Map<String, byte[]> classes, Path gameDir) throws IOException {
        MessageDigest md = SplitPackageResolver.sha256();
        try (InputStream in = Files.newInputStream(original)) {
            byte[] buffer = new byte[1 << 16];
            for (int n; (n = in.read(buffer)) >= 0; ) md.update(buffer, 0, n);
        }
        for (var e : classes.entrySet()) {
            md.update((e.getKey() + '\0' + e.getValue().length + '\0').getBytes(StandardCharsets.UTF_8));
            md.update(e.getValue());
        }
        String stamp = HexFormat.of().formatHex(md.digest());
        String where = HexFormat.of().formatHex(SplitPackageResolver.sha256().digest(original.toAbsolutePath().normalize().toString().getBytes(StandardCharsets.UTF_8))).substring(0, 12);
        Path dir = gameDir.resolve(".legacyconnector").resolve("contentpacks").resolve(where);
        Path jar = dir.resolve(original.getFileName().toString());
        Path stampFile = dir.resolve("content.stamp");
        if (Files.exists(jar) && Files.exists(stampFile) && stamp.equals(Files.readString(stampFile).trim())) return jar;

        Files.createDirectories(dir);
        Files.deleteIfExists(stampFile);
        Path tmp = Files.createTempFile(dir, "merge", ".tmp");
        try {
            try (ZipFile zip = new ZipFile(original.toFile()); OutputStream os = Files.newOutputStream(tmp); ZipOutputStream out = new ZipOutputStream(os)) {
                Set<String> written = new HashSet<>();
                for (ZipEntry e : zip.stream().map(ZipEntry.class::cast).toList()) {
                    if (!written.add(e.getName())) continue;
                    put(out, e.getName());
                    if (!e.isDirectory()) try (InputStream in = zip.getInputStream(e)) {
                        in.transferTo(out);
                    }
                    out.closeEntry();
                }
                for (var e : classes.entrySet()) {
                    put(out, e.getKey());
                    out.write(e.getValue());
                    out.closeEntry();
                }
            }
            Files.move(tmp, jar, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(tmp);
        }
        Files.writeString(stampFile, stamp);
        return jar;
    }

    private static void put(ZipOutputStream out, String name) throws IOException {
        ZipEntry entry = new ZipEntry(name);
        entry.setTimeLocal(java.time.LocalDateTime.of(1980, 2, 1, 0, 0));
        out.putNextEntry(entry);
    }

    /**
     * The folder names (lower case, without leading and trailing slashes) in the constants of a jar with a class that asks {@code URLClassLoader} for
     * {@code addURL} by reflection; empty for every other jar.
     */
    static Set<String> foldersNamed(Path jar) throws IOException {
        Set<String> names = new HashSet<>();
        boolean adds = false;
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            for (ZipEntry e : zip.stream().filter(e -> e.getName().endsWith(".class")).map(ZipEntry.class::cast).toList()) {
                byte[] bytes;
                try (InputStream in = zip.getInputStream(e)) {
                    bytes = in.readAllBytes();
                }
                String text = new String(bytes, StandardCharsets.ISO_8859_1);
                boolean files = text.contains("java/io/File");
                boolean addUrl = !adds && text.contains("addURL") && text.contains("java/net/URLClassLoader") && text.contains("java/lang/reflect/Method");
                if (!files && !addUrl) continue;
                ClassNode node = new ClassNode();
                try {
                    new ClassReader(bytes).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                } catch (RuntimeException unreadable) {
                    continue;
                }
                if (addUrl) adds = asksForAddUrl(node);
                if (files) constants(node, names);
            }
        }
        return adds ? names : Set.of();
    }

    private static boolean asksForAddUrl(ClassNode node) {
        for (MethodNode m : node.methods) {
            boolean name = false, type = false;
            for (AbstractInsnNode insn : m.instructions) {
                if (!(insn instanceof LdcInsnNode ldc)) continue;
                name |= "addURL".equals(ldc.cst);
                type |= ldc.cst instanceof org.objectweb.asm.Type t && t.getInternalName().equals("java/net/URLClassLoader");
            }
            if (name && type) return true;
        }
        return false;
    }

    private static void constants(ClassNode node, Set<String> names) {
        for (var f : node.fields) if (f.value instanceof String s) folder(s, names);
        for (MethodNode m : node.methods) for (AbstractInsnNode insn : m.instructions) if (insn instanceof LdcInsnNode ldc && ldc.cst instanceof String s) folder(s, names);
    }

    private static void folder(String constant, Set<String> names) {
        if (constant.isEmpty() || constant.length() > 128) return;
        String name = constant.replace('\\', '/').replaceAll("^\\.?/+|/+$", "").toLowerCase(Locale.ROOT);
        if (!name.isEmpty()) names.add(name);
    }
}
