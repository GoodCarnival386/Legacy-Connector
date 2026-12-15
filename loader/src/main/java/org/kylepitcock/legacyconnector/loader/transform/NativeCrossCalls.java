package org.kylepitcock.legacyconnector.loader.transform;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.AbstractMap;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiFunction;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import org.kylepitcock.legacyconnector.loader.LegacyJar;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;
import org.kylepitcock.legacyconnector.loader.shim.ClassInfo;
import org.kylepitcock.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Native 1.21.1 mods calling a library that runs here as a hosted 1.12.2 or 1.7.10 jar. A mod written for the library's 1.21.1 release finds the
 * hosted jar's classes under the same names (legacy jars keep their package names), but every method that takes or returns a game object names
 * the old version's class ({@code worksWith(World, BlockPos, EnumFacing)} where the 1.21.1 release has {@code worksWith(Level, BlockPos, Direction)}),
 * so the native call ends in {@code NoSuchMethodError} and the native class's override is never called.
 *
 * <p>While the mods are discovered, {@link #prepare} lists the classes of the native jars whose constant pool names a class only a hosted legacy jar
 * has. When the game loads one of them, the loader's coremod ({@code NativeCrossCallsCoreMod}) hands it to {@link #rewrite}: the same cross-version
 * rewrite legacy versions use between themselves ({@link CrossVersionCalls#applyNative}), with the native class's modern game types converted to the
 * hosted version's at each call and in a bridge for each override. Calls whose descriptors hold no game types link as they are.
 *
 * <p>Limits: an API whose names changed between the releases is not matched (the call still fails, now at link time with the member named); a
 * subclass of a rewritten native class gets no bridges of its own; values typed {@code Object} or as a collection are passed unconverted.
 * Jar-in-Jar libraries of native mods are not scanned.
 */
public final class NativeCrossCalls {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/NativeCrossCalls");
    private static final String CACHE = "native-cross-calls.txt";

    private record State(CrossVersionFit.Result fit, ShimIndex shim, BiFunction<LegacyVersion, String, String> linkDesc, Map<String, Path> targets) {}

    private static volatile State state;
    private static final Map<Path, Map<String, ClassInfo>> PEERS = new ConcurrentHashMap<>();
    private static final AtomicInteger REWRITTEN = new AtomicInteger();

    private NativeCrossCalls() {}

    /**
     * Finds the native classes to rewrite. {@code hosted}: the legacy jars that load; {@code candidates}: the jars of the mods folder (legacy ones
     * and the layer's own jar are told apart and skipped). Results per native jar are cached in {@code cacheDir} by jar size, time and the hosted
     * classes' fingerprint.
     */
    public static void prepare(List<LegacyJar> hosted, List<Path> candidates, ShimIndex shim, BiFunction<LegacyVersion, String, String> linkDesc, Path cacheDir) {
        state = null;
        List<Path> natives = new ArrayList<>();
        Set<String> nativePackages = new HashSet<>();
        for (Path p : candidates) {
            try (ZipFile zip = new ZipFile(p.toFile())) {
                if (zip.getEntry("META-INF/neoforge.mods.toml") == null) continue;
                if (zip.getEntry("org/kylepitcock/legacyconnector/LegacyConnector.class") != null) continue; // the layer's own runtime
                natives.add(p);
                var en = zip.entries();
                while (en.hasMoreElements()) {
                    String n = en.nextElement().getName();
                    int slash = n.lastIndexOf('/');
                    if (n.endsWith(".class") && slash > 0 && !n.startsWith("META-INF/")) nativePackages.add(n.substring(0, slash));
                }
            } catch (IOException | RuntimeException e) {
                // not a readable jar: FML reports it
            }
        }
        if (natives.isEmpty()) return;
        CrossVersionFit.Result fit = CrossVersionFit.forNative(hosted, nativePackages);
        if (fit.owners().isEmpty()) return;
        String fingerprint = Integer.toHexString(new TreeMap<>(fit.owners()).hashCode());
        Path cacheFile = cacheDir == null ? null : cacheDir.resolve(CACHE);
        Map<String, List<String>> cached = readCache(cacheFile, fingerprint);
        Map<String, List<String>> found = new ConcurrentHashMap<>();
        natives.parallelStream().forEach(jar -> {
            String key = cacheKey(jar);
            List<String> hit = key == null ? null : cached.get(key);
            found.put(key == null ? jar.toString() : key, hit != null ? hit : scan(jar, fit.owners().keySet()));
        });
        writeCache(cacheFile, fingerprint, found);
        Map<String, Path> targets = new HashMap<>();
        Map<String, Integer> perJar = new TreeMap<>();
        for (Path jar : natives) {
            String key = cacheKey(jar);
            List<String> classes = found.getOrDefault(key == null ? jar.toString() : key, List.of());
            for (String c : classes) targets.put(c.replace('/', '.'), jar);
            if (!classes.isEmpty()) perJar.put(jar.getFileName().toString(), classes.size());
        }
        if (targets.isEmpty()) return;
        state = new State(fit, shim, linkDesc, Collections.unmodifiableMap(targets));
        LOG.info("Legacy Connector: {} classes of native mods call classes of hosted legacy jars; their game objects are converted at those calls: {}",
                targets.size(), perJar);
    }

    /** The binary names ({@code a.b.C}) of the native classes to rewrite; empty when none (or before {@link #prepare}). */
    public static Set<String> targets() {
        State s = state;
        return s == null ? Set.of() : s.targets().keySet();
    }

    /** Rewrites one native class (see the class comment); returns whether it changed. */
    public static boolean rewrite(ClassNode node) {
        State s = state;
        if (s == null) return false;
        Path jar = s.targets().get(node.name.replace('/', '.'));
        if (jar == null) return false;
        Hierarchy hierarchy = new Hierarchy(s.shim(), NativeCrossCalls.class.getClassLoader(), peers(jar), LegacyVersion.V1_20_1);
        hierarchy.addLocal(ClassInfo.of(node));
        CrossVersionCalls.Result r;
        try {
            r = CrossVersionCalls.applyNative(node, s.fit(), hierarchy, s.shim(), s.linkDesc());
        } catch (RuntimeException e) {
            LOG.warn("Legacy Connector: could not convert the calls of native class {} into hosted legacy classes: {}", node.name, e.toString());
            return false;
        }
        if (!r.changed()) return false;
        int n = REWRITTEN.incrementAndGet();
        LOG.debug("Legacy Connector: native class {}: {} call(s) and {} bridge(s) to hosted legacy classes", node.name, r.calls(), r.bridges());
        if (n == 1) LOG.info("Legacy Connector: converting native mods' calls into hosted legacy classes (first: {})", node.name);
        return true;
    }

    /** The internal names of {@code jar}'s classes whose constant pool names one of {@code hosted}. */
    static List<String> scan(Path jar, Set<String> hosted) {
        List<String> out = new ArrayList<>();
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            var en = zip.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                String n = e.getName();
                if (!n.endsWith(".class") || n.startsWith("META-INF/") || n.equals("module-info.class")) continue;
                byte[] b;
                try (InputStream in = zip.getInputStream(e)) {
                    b = in.readAllBytes();
                }
                if (namesAny(b, hosted)) out.add(n.substring(0, n.length() - ".class".length()));
            }
        } catch (IOException | RuntimeException e) {
            LOG.debug("Legacy Connector: could not scan {} for calls into hosted legacy classes: {}", jar, e.toString());
        }
        Collections.sort(out);
        return out;
    }

    /** Whether the class file's constant pool has a class entry (or a descriptor) naming one of {@code hosted}. */
    static boolean namesAny(byte[] classFile, Set<String> hosted) {
        ClassReader r;
        try {
            r = new ClassReader(classFile);
        } catch (RuntimeException notAClass) {
            return false;
        }
        char[] buf = new char[r.getMaxStringLength()];
        for (int i = 1; i < r.getItemCount(); i++) {
            int off = r.getItem(i);
            if (off == 0) continue; // the second slot of a long or double
            int tag = classFile[off - 1];
            if (tag == 7) { // CONSTANT_Class
                String name = r.readUTF8(off, buf);
                if (name == null) continue;
                if (name.startsWith("[")) {
                    int l = name.indexOf('L');
                    if (l < 0) continue;
                    name = name.substring(l + 1, name.length() - 1);
                }
                if (hosted.contains(name)) return true;
            } else if (tag == 12) { // CONSTANT_NameAndType: a field or method typed with a hosted class
                String desc = r.readUTF8(off + 2, buf);
                if (desc != null && descNames(desc, hosted)) return true;
            }
        }
        return false;
    }

    private static boolean descNames(String desc, Set<String> hosted) {
        for (int i = desc.indexOf('L'); i >= 0; i = desc.indexOf('L', i + 1)) {
            int end = desc.indexOf(';', i);
            if (end < 0) return false;
            if (hosted.contains(desc.substring(i + 1, end))) return true;
            i = end;
        }
        return false;
    }

    /** The native jar's classes as hierarchy peers, read on demand (only {@code get} and {@code containsKey} are asked). */
    private static Map<String, ClassInfo> peers(Path jar) {
        return PEERS.computeIfAbsent(jar, j -> new AbstractMap<>() {
            private final Map<String, java.util.Optional<ClassInfo>> read = new ConcurrentHashMap<>();

            @Override
            public ClassInfo get(Object key) {
                if (!(key instanceof String name)) return null;
                return read.computeIfAbsent(name, n -> {
                    try (ZipFile zip = new ZipFile(j.toFile())) {
                        ZipEntry e = zip.getEntry(n + ".class");
                        if (e == null) return java.util.Optional.empty();
                        ClassNode c = new ClassNode();
                        try (InputStream in = zip.getInputStream(e)) {
                            new ClassReader(in.readAllBytes()).accept(c, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                        }
                        return java.util.Optional.of(ClassInfo.of(c));
                    } catch (IOException | RuntimeException ex) {
                        return java.util.Optional.empty();
                    }
                }).orElse(null);
            }

            @Override
            public boolean containsKey(Object key) {
                return get(key) != null;
            }

            @Override
            public Set<Entry<String, ClassInfo>> entrySet() {
                throw new UnsupportedOperationException("native jar classes are read one at a time");
            }
        });
    }

    private static String cacheKey(Path jar) {
        try {
            return jar.toAbsolutePath() + "|" + Files.size(jar) + "|" + Files.getLastModifiedTime(jar).toMillis();
        } catch (IOException e) {
            return null;
        }
    }

    /** Cache file: a fingerprint line, then per jar {@code key\tclass,class,...}. */
    private static Map<String, List<String>> readCache(Path file, String fingerprint) {
        Map<String, List<String>> out = new HashMap<>();
        if (file == null || !Files.isRegularFile(file)) return out;
        try {
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            if (lines.isEmpty() || !lines.get(0).equals(fingerprint)) return out;
            for (String l : lines.subList(1, lines.size())) {
                int tab = l.lastIndexOf('\t');
                if (tab < 0) continue;
                String v = l.substring(tab + 1);
                out.put(l.substring(0, tab), v.isEmpty() ? List.of() : List.of(v.split(",")));
            }
        } catch (IOException | RuntimeException e) {
            out.clear();
        }
        return out;
    }

    private static void writeCache(Path file, String fingerprint, Map<String, List<String>> found) {
        if (file == null) return;
        StringBuilder sb = new StringBuilder(fingerprint).append('\n');
        for (var e : new TreeMap<>(found).entrySet()) sb.append(e.getKey()).append('\t').append(String.join(",", e.getValue())).append('\n');
        try {
            Files.createDirectories(file.getParent());
            Path tmp = file.resolveSibling(CACHE + ".tmp");
            Files.writeString(tmp, sb, StandardCharsets.UTF_8);
            Files.move(tmp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException | RuntimeException e) {
            LOG.debug("Legacy Connector: could not write {}: {}", file, e.toString());
        }
    }
}
