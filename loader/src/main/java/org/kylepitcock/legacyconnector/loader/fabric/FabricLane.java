package org.kylepitcock.legacyconnector.loader.fabric;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.kylepitcock.legacyconnector.loader.ArchiveBudget;
import org.kylepitcock.legacyconnector.loader.ArchivePaths;
import org.kylepitcock.legacyconnector.loader.LoaderFlags;
import org.kylepitcock.legacyconnector.loader.shim.ClassInfo;
import org.kylepitcock.legacyconnector.loader.shim.ShimIndex;
import org.kylepitcock.legacyconnector.loader.tools.ToolTemp;
import org.kylepitcock.legacyconnector.loader.transform.NativeClasses1201;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fabric mods of Minecraft 1.20.1 in the game (docs/wiki/Fabric-1.20.1.md; off unless {@code versions.fabric1201=true}). The jars of
 * {@code mods/fabric-1.20.1/} are translated into the cache and handed to Sinytra Connector through its {@code connector.additionalModLocations} setting,
 * which it reads after every mod locator has run, so in the same launch. Connector and Forgified Fabric API are the player's to install.
 */
public final class FabricLane {
    /** {@code mods/fabric-1.20.1/}: Connector reads {@code mods/} itself only, so it never sees the untranslated jars here. */
    public static final String FOLDER = "fabric-1.20.1";
    public static final String CONFIG_KEY = "versions.fabric1201";
    /** Connector's own setting: files or folders with more Fabric mods, separated by commas. */
    static final String CONNECTOR_LOCATIONS = "connector.additionalModLocations";
    private static final Logger LOG = LoggerFactory.getLogger("Legacy Connector");

    /** Limit for a text file that is only looked at. */
    static final long MAX_TEXT = 64L << 20;

    private static volatile boolean configured;

    /** Lines for the report: jars not loaded, and what became of the others. */
    public final List<String> notLoaded = new ArrayList<>(), loaded = new ArrayList<>();
    private final List<Path> jars = new ArrayList<>();
    private final FabricNameTable table;
    private boolean connector;
    private Path fabricApi;

    public FabricLane() {
        this(null);
    }

    /** @param table the name table instead of the packed one (tests) */
    FabricLane(FabricNameTable table) {
        this.table = table;
    }

    public static void configure(Properties config) {
        configured = "true".equalsIgnoreCase(config.getProperty(CONFIG_KEY, "").trim());
    }

    /** The system property when set, else the config key; default false (the lane has not run in a game yet). */
    public static boolean enabled() {
        String prop = LoaderFlags.FABRIC1201.get();
        return prop != null && !prop.isBlank() && !"unset".equals(prop) ? Boolean.parseBoolean(prop.trim()) : configured;
    }

    /** What the report adds for a Fabric jar the lane would take if it were on; empty for any other. */
    public static String hint(Path jar) {
        FabricMetadata meta = enabled() ? null : FabricMetadata.of(jar);
        return meta != null && meta.for1201(false) ? "; " + CONFIG_KEY + "=true turns on the experimental translation of Fabric 1.20.1 mods" : "";
    }

    /**
     * Finds the lane's jars, before the scan of the legacy jars and before Connector looks into {@code mods/}: a Fabric 1.20.1 jar there is moved into the
     * lane's folder ({@code sort}, {@code legacy.autoSortMods}).
     */
    public void collect(Path modsDir, boolean sort) {
        if (!enabled()) return;
        Map<String, String> installed = new HashMap<>(); // mod id to the file in mods/ the game or Connector loads it from
        for (Path jar : archives(modsDir)) {
            try (ZipFile zip = new ZipFile(jar.toFile())) {
                if (text(zip, "META-INF/services/net.neoforged.neoforgespi.locating.IDependencyLocator").contains("org.sinytra.connector")) connector = true;
                String toml = text(zip, "META-INF/neoforge.mods.toml");
                if (toml.contains("\"fabric_api\"") && toml.contains("Forgified Fabric API")) fabricApi = jar;
                for (var m = MOD_ID.matcher(toml); m.find(); ) installed.put(key(m.group(1)), jar.getFileName().toString());
                // a jar with a Forge or NeoForge part is that lane's
                if (!toml.isEmpty() || zip.getEntry("META-INF/mods.toml") != null) continue;
            } catch (IOException | RuntimeException e) {
                continue; // an unreadable archive is reported by the scan
            }
            FabricMetadata meta = FabricMetadata.of(jar);
            if (meta == null) continue;
            if (!meta.for1201(false)) {
                installed.put(key(meta.id()), jar.getFileName().toString());
                continue;
            }
            Path target = modsDir.resolve(FOLDER).resolve(jar.getFileName());
            String why = !sort ? "legacy.autoSortMods=false" : Files.exists(target) ? "a file of that name is already there" : null;
            if (why == null) {
                try {
                    Files.createDirectories(target.getParent());
                    Files.move(jar, target);
                    LOG.info("Legacy Connector: moved {} (a Fabric mod for Minecraft 1.20.1) into mods/{}/", jar.getFileName(), FOLDER);
                    continue;
                } catch (IOException | RuntimeException e) {
                    why = e.toString();
                }
            }
            refuse(jar, "a Fabric mod for Minecraft 1.20.1 is translated from mods/" + FOLDER + "/ only; move it there yourself (" + why + ")");
        }
        Map<String, Path> byId = new HashMap<>();
        for (Path jar : archives(modsDir.resolve(FOLDER))) {
            FabricMetadata meta = FabricMetadata.of(jar);
            if (meta == null) refuse(jar, "no fabric.mod.json that can be read");
            else if (!meta.for1201(true)) refuse(jar, "its fabric.mod.json is for another Minecraft version than 1.20.1");
            else if (key(meta.id()).equals("fabric_api") || key(meta.id()).equals("fabric")) {
                refuse(jar, "Fabric API for Minecraft 1.20.1; Forgified Fabric API for 1.21.1 takes its place");
            } else if (installed.containsKey(key(meta.id()))) refuse(jar, "the mod is installed for Minecraft 1.21.1 (" + installed.get(key(meta.id())) + "), which is used");
            else {
                Path other = byId.get(key(meta.id()));
                if (other != null) {
                    // two downloads of one mod: the newer one, like the duplicate rule of the other versions
                    boolean newer = FabricVersions.compare(meta.version(), FabricMetadata.of(other).version()) > 0;
                    refuse(newer ? other : jar, "the same mod as " + (newer ? jar : other).getFileName() + ", which is used");
                    if (!newer) continue;
                    jars.remove(other);
                }
                byId.put(key(meta.id()), jar);
                jars.add(jar);
            }
        }
    }

    /** Translates the collected jars (or takes them from the cache) and tells Connector where they are. Never throws: a failure is a report line. */
    public void run(Path cacheDir, ShimIndex shim, List<Path> nativeMods, String buildId) {
        if (jars.isEmpty()) return;
        if (!connector || fabricApi == null) {
            String need = connector ? "Forgified Fabric API" : fabricApi != null ? "Sinytra Connector" : "Sinytra Connector and Forgified Fabric API";
            for (Path jar : jars) refuse(jar, "a Fabric mod: install " + need + " for Minecraft 1.21.1 to load it");
            return;
        }
        Path work = null;
        try (GameCode game = GameCode.installed()) {
            Path out = cacheDir.resolve("fabric").resolve(key(nativeMods, buildId));
            // written last: a folder without it is a translation that was cut off
            Path done = out.resolve("done.txt");
            if (!Files.exists(done)) {
                clear(out.getParent());
                work = Files.createTempDirectory(Files.createDirectories(cacheDir), "fabric-work");
                List<Path> natives = new ArrayList<>(nativeMods);
                natives.addAll(modules(fabricApi, Files.createDirectories(work.resolve("api"))));
                NativeClasses1201.setJars(natives); // the scan of the legacy jars sets its own list again after this
                List<String> failed = translate(shim, natives, work, out, game);
                Files.write(done, failed);
            }
            List<String> failed = Files.readAllLines(done);
            for (String line : failed) notLoaded.add(line);
            List<String> report = Files.readAllLines(out.resolve("report.txt"));
            for (Path jar : archives(out)) {
                String name = jar.getFileName() + ": ";
                loaded.add(name + "translated for Minecraft 1.21.1, loaded by Sinytra Connector (experimental)");
                for (String line : report) if (line.startsWith(name)) loaded.add("  " + line.substring(name.length()));
            }
            String before = System.getProperty(CONNECTOR_LOCATIONS);
            // the folder, not the files: the setting is split at commas, which a jar's name may hold
            if (!loaded.isEmpty()) System.setProperty(CONNECTOR_LOCATIONS, (before == null || before.isBlank() ? "" : before + ",") + out.toAbsolutePath());
            LOG.info("Legacy Connector: {} Fabric 1.20.1 mods handed to Sinytra Connector, {} not translated", loaded.size(), failed.size());
        } catch (IOException | RuntimeException | LinkageError e) {
            LOG.error("Legacy Connector: could not translate the Fabric mods of mods/{}/", FOLDER, e);
            for (Path jar : jars) notLoaded.add(jar.getFileName() + ": could not be translated (" + e + ")");
        } finally {
            if (work != null) ToolTemp.deleteTree(work);
        }
    }

    /** Lines for the jars that could not be translated; a jar that breaks is taken out and the rest of the set translated without it. */
    private List<String> translate(ShimIndex shim, List<Path> natives, Path work, Path out, GameCode game) throws IOException {
        List<String> failed = new ArrayList<>();
        FabricTranslator translator = new FabricTranslator(shim, work, table != null ? table : FabricNameTable.get("1.20.1")).platform(mixinAdditions(natives)).game(game);
        for (Path jar : jars) {
            try {
                translator.add(jar);
            } catch (IOException | RuntimeException e) {
                LOG.error("Legacy Connector: could not read the Fabric mod {}", jar.getFileName(), e);
                failed.add(jar.getFileName() + ": could not be read (" + e + ")");
            }
        }
        List<String> report = new ArrayList<>();
        for (FabricTranslator.Result r : translator.translate(out)) {
            for (String line : r.report) report.add(r.file + ": " + line);
            if (r.failure == null) continue;
            LOG.error("Legacy Connector: could not translate the Fabric mod {}", r.file, r.failure);
            failed.add(r.file + ": could not be translated (" + r.failure + ")");
        }
        Files.write(out.resolve("report.txt"), report);
        return failed;
    }

    /** The modules of Fabric API (nested jars), unpacked: the translation reads their classes. */
    public static List<Path> modules(Path api, Path dir) throws IOException {
        List<Path> out = new ArrayList<>();
        ArchiveBudget budget = new ArchiveBudget();
        try (ZipFile zip = new ZipFile(api.toFile())) {
            for (var en = zip.entries(); en.hasMoreElements(); ) {
                ZipEntry e = en.nextElement();
                if (!e.getName().endsWith(".jar")) continue;
                Path target = ArchivePaths.child(dir, ArchivePaths.plainArchiveName(e.getName()));
                if (target == null) continue;
                try (InputStream in = zip.getInputStream(e)) {
                    budget.copyTo(in, target);
                }
                out.add(target);
            }
        }
        return out;
    }

    /** The mixin classes of the installed native mods: what they add to Minecraft classes (Fabric API's injected interfaces) links for a translated mod. */
    public static Map<String, ClassInfo> mixinAdditions(List<Path> natives) {
        Map<String, ClassInfo> out = new HashMap<>();
        for (Path jar : natives) {
            try (ZipFile zip = new ZipFile(jar.toFile())) {
                for (var en = zip.entries(); en.hasMoreElements(); ) {
                    ZipEntry e = en.nextElement();
                    if (!e.getName().endsWith(".class") || !e.getName().toLowerCase(java.util.Locale.ROOT).contains("mixin")) continue;
                    try (InputStream in = zip.getInputStream(e)) {
                        ClassInfo info = org.kylepitcock.legacyconnector.loader.transform.SoftLink1201.mixinInfo(in.readAllBytes());
                        if (info != null) out.putIfAbsent(info.name, info);
                    }
                }
            } catch (IOException | RuntimeException e) {
                // an unreadable native jar is FML's to report
            }
        }
        return out;
    }

    private static final java.util.regex.Pattern MOD_ID = java.util.regex.Pattern.compile("(?ms)^\\s*\\[\\[mods]]\\s*$(?:(?!^\\s*\\[).)*?^\\s*modId\\s*=\\s*[\"']([^\"']+)[\"']");

    /** Fabric's {@code my-mod} is {@code my_mod} on NeoForge. */
    private static String key(String id) {
        return id.replace('-', '_');
    }

    private void refuse(Path jar, String why) {
        LOG.warn("Legacy Connector: {} is not loaded: {}", jar.getFileName(), why);
        notLoaded.add(jar.getFileName() + ": " + why);
    }

    private String key(List<Path> natives, String buildId) throws IOException {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            md.update(buildId.getBytes(StandardCharsets.UTF_8));
            for (Path jar : jars) {
                md.update(jar.getFileName().toString().getBytes(StandardCharsets.UTF_8));
                md.update(Files.readAllBytes(jar));
            }
            List<String> others = new ArrayList<>();
            for (Path jar : natives) others.add(jar.getFileName() + ":" + Files.size(jar));
            others.add(fabricApi.getFileName() + ":" + Files.size(fabricApi));
            others.sort(null);
            md.update(others.toString().getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(md.digest(), 0, 12);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Older translations: one set is kept. */
    private static void clear(Path dir) throws IOException {
        if (!Files.isDirectory(dir)) return;
        try (Stream<Path> old = Files.list(dir)) {
            old.toList().forEach(ToolTemp::deleteTree);
        }
    }

    private static List<Path> archives(Path dir) {
        if (!Files.isDirectory(dir)) return List.of();
        try (Stream<Path> files = Files.list(dir)) {
            return files.filter(f -> f.getFileName().toString().toLowerCase(java.util.Locale.ROOT).endsWith(".jar") && Files.isRegularFile(f))
                    .sorted(Comparator.comparing(f -> f.getFileName().toString().toLowerCase(java.util.Locale.ROOT))).toList();
        } catch (IOException e) {
            return List.of();
        }
    }

    private static String text(ZipFile zip, String entry) throws IOException {
        ZipEntry e = zip.getEntry(entry);
        if (e == null) return "";
        try (InputStream in = zip.getInputStream(e)) {
            return new String(new ArchiveBudget(MAX_TEXT, MAX_TEXT).read(in), StandardCharsets.UTF_8);
        }
    }
}
