package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.util.List;
import java.util.Properties;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import java.util.stream.Stream;
import javax.tools.JavaCompiler;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

class AddonClassPatchersTest {
    @TempDir
    Path dir;

    @AfterEach
    void reset() throws IOException {
        Path empty = Files.createDirectories(dir.resolve("none"));
        AddonClassPatchers.init(empty, new Properties());
    }

    /** A patcher that adds a field to {@code mod/Target}, and throws (after half a change) on {@code mod/Broken}. */
    private static final String PATCHER = """
            package addon.patches;

            import java.util.List;
            import java.util.Set;
            import org.kylepitcock.legacyconnector.api.loader.LegacyClassPatcher;
            import org.objectweb.asm.Opcodes;
            import org.objectweb.asm.tree.ClassNode;
            import org.objectweb.asm.tree.FieldNode;

            public final class Patcher implements LegacyClassPatcher {
                public void configure(java.nio.file.Path dir) { System.setProperty("addonpatchers.test.gamedir", dir.toString()); }
                public String id() { return "test_patch"; }
                public Set<String> targets(String version) {
                    return "1.7.10".equals(version) ? Set.of("mod/Target", "mod.Broken") : Set.of();
                }
                public List<String> patch(ClassNode node, String version) {
                    node.fields.add(new FieldNode(Opcodes.ACC_PUBLIC, "patched", "Z", null, null));
                    if (node.name.equals("mod/Broken")) throw new IllegalStateException("shape changed");
                    return List.of("added a field to " + node.name);
                }
            }
            """;

    private Path patcherJar(Path mods) throws IOException {
        Path src = Files.createDirectories(dir.resolve("src/addon/patches"));
        Files.writeString(src.resolve("Patcher.java"), PATCHER);
        Path out = Files.createDirectories(dir.resolve("classes"));
        JavaCompiler javac = ToolProvider.getSystemJavaCompiler();
        assertNotNull(javac, "tests need a JDK");
        int rc = javac.run(null, null, null, "-d", out.toString(), "-cp", System.getProperty("java.class.path"), src.resolve("Patcher.java").toString());
        assertEquals(0, rc, "patcher source compiles");
        Path jar = mods.resolve("addon.jar");
        try (JarOutputStream zip = new JarOutputStream(Files.newOutputStream(jar))) {
            zip.putNextEntry(new JarEntry("addon/patches/Patcher.class"));
            zip.write(Files.readAllBytes(out.resolve("addon/patches/Patcher.class")));
            zip.closeEntry();
            zip.putNextEntry(new JarEntry("addon/runtime/Hooks.class"));
            zip.write(new byte[] {(byte) 0xCA, (byte) 0xFE});
            zip.closeEntry();
            zip.putNextEntry(new JarEntry(AddonClassPatchers.SERVICE));
            zip.write("addon.patches.Patcher\n".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return jar;
    }

    private static ClassNode node(String name) {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V1_6;
        n.access = Opcodes.ACC_PUBLIC;
        n.name = name;
        n.superName = "java/lang/Object";
        n.fields.add(new FieldNode(Opcodes.ACC_PUBLIC, "original", "I", null, null));
        n.methods.add(new MethodNode(Opcodes.ACC_PUBLIC, "run", "()V", null, null));
        return n;
    }

    private static Path legacyJar(Path where, String... classes) throws IOException {
        try (OutputStream o = Files.newOutputStream(where); JarOutputStream zip = new JarOutputStream(o)) {
            for (String c : classes) {
                zip.putNextEntry(new JarEntry(c + ".class"));
                zip.write(new byte[] {1});
                zip.closeEntry();
            }
        }
        return where;
    }

    private static byte[] key(Path jar, String version) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        md.update((byte) 1);
        AddonClassPatchers.updateDigest(md, jar, version);
        return md.digest();
    }

    @Test
    void patchesTargetsOnlyAndRollsBackAFailedPatch() throws Exception {
        Path mods = Files.createDirectories(dir.resolve("mods"));
        patcherJar(mods);
        AddonClassPatchers.init(mods, new Properties());
        assertTrue(AddonClassPatchers.any());
        assertEquals(mods.toAbsolutePath().getParent().toString(), System.getProperty("addonpatchers.test.gamedir"), "configure gets the game directory");

        ClassNode target = node("mod/Target");
        List<String> notes = AddonClassPatchers.apply(target, "1.7.10");
        assertEquals(List.of("[test_patch] added a field to mod/Target"), notes);
        assertTrue(target.fields.stream().anyMatch(f -> f.name.equals("patched")));

        ClassNode other = node("mod/Other");
        assertEquals(List.of(), AddonClassPatchers.apply(other, "1.7.10"));
        ClassNode otherVersion = node("mod/Target");
        assertEquals(List.of(), AddonClassPatchers.apply(otherVersion, "1.12.2"));
        assertEquals(1, otherVersion.fields.size());

        ClassNode broken = node("mod/Broken");
        List<String> failed = AddonClassPatchers.apply(broken, "1.7.10");
        assertEquals(1, failed.size());
        assertTrue(failed.get(0).startsWith("[test_patch] skipped for mod/Broken"), failed.get(0));
        assertEquals(List.of("original"), broken.fields.stream().map(f -> f.name).toList(), "a failed patch leaves the class as it was");
        assertEquals(1, broken.methods.size());
    }

    @Test
    void addonClassesAreNotAbsentAndKeyOnlyPatchedJars() throws Exception {
        Path mods = Files.createDirectories(dir.resolve("mods"));
        patcherJar(mods);
        Path patched = legacyJar(dir.resolve("patched.jar"), "mod/Target", "mod/Other");
        Path untouched = legacyJar(dir.resolve("untouched.jar"), "mod/Other");

        AddonClassPatchers.init(Files.createDirectories(dir.resolve("none")), new Properties());
        byte[] patchedBefore = key(patched, "1.7.10");
        byte[] untouchedBefore = key(untouched, "1.7.10");
        assertFalse(AddonClassPatchers.providesClass("addon/runtime/Hooks"));

        AddonClassPatchers.init(mods, new Properties());
        assertTrue(AddonClassPatchers.providesClass("addon/runtime/Hooks"));
        assertTrue(AddonClassPatchers.providesClass("addon/patches/Patcher"));
        assertFalse(AddonClassPatchers.providesClass("addon/runtime/Missing"));
        assertFalse(java.util.Arrays.equals(patchedBefore, key(patched, "1.7.10")), "a patched jar's key holds the patcher jar");
        assertArrayEquals(untouchedBefore, key(untouched, "1.7.10"), "a jar without targets keeps its key");
        assertArrayEquals(patchedBefore, key(patched, "1.12.2"), "targets are per version");
    }

    @Test
    void switchesTurnPatchersOff() throws Exception {
        Path mods = Files.createDirectories(dir.resolve("mods"));
        patcherJar(mods);
        Properties all = new Properties();
        all.setProperty("addons.classPatches", "false");
        AddonClassPatchers.init(mods, all);
        assertFalse(AddonClassPatchers.any());
        assertFalse(AddonClassPatchers.providesClass("addon/runtime/Hooks"));

        Properties one = new Properties();
        one.setProperty("addons.classPatches.test_patch", "false");
        AddonClassPatchers.init(mods, one);
        assertFalse(AddonClassPatchers.any());
        ClassNode target = node("mod/Target");
        assertEquals(List.of(), AddonClassPatchers.apply(target, "1.7.10"));
    }

    @Test
    void jarsWithoutTheServiceFileAreIgnored() throws Exception {
        Path mods = Files.createDirectories(dir.resolve("mods"));
        legacyJar(mods.resolve("plain.jar"), "a/B");
        Files.writeString(mods.resolve("notes.txt"), "x");
        AddonClassPatchers.init(mods, new Properties());
        assertFalse(AddonClassPatchers.any());
        try (Stream<Path> s = Files.list(mods)) {
            assertEquals(2, s.count());
        }
    }
}
