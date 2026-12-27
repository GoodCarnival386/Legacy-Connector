package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/** A 1.7.10 translation is used again in another set while everything it asked about the set is answered alike, and is not when one answer differs. */
class SetAnswersHostedTest {
    @TempDir Path dir;
    private int n;

    private static byte[] type(String name, String parent, String... methods) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, name, null, parent, null);
        for (String m : methods) {
            var v = w.visitMethod(Opcodes.ACC_PUBLIC, m, "()V", null, null);
            v.visitCode();
            if (parent.startsWith("lib/")) {
                v.visitVarInsn(Opcodes.ALOAD, 0);
                v.visitMethodInsn(Opcodes.INVOKEVIRTUAL, name, "inherited", "()V", false);
            }
            v.visitInsn(Opcodes.RETURN);
            v.visitMaxs(1, 1);
            v.visitEnd();
        }
        w.visitEnd();
        return w.toByteArray();
    }

    private LegacyJar jar(String name, byte[]... classes) throws Exception {
        Path file = Files.createDirectories(dir.resolve("set" + n++)).resolve(name);
        try (var out = new JarOutputStream(Files.newOutputStream(file))) {
            for (byte[] c : classes) {
                out.putNextEntry(new JarEntry(new org.objectweb.asm.ClassReader(c).getClassName() + ".class"));
                out.write(c);
                out.closeEntry();
            }
        }
        LegacyJar jar = new LegacyJar(file);
        jar.version = LegacyVersion.V1_7_10;
        return jar;
    }

    /** A launch with these jars; the first is the one whose translation is looked at. */
    private TranslationDeps.Answers launch(LegacyJarTransformer transformer, List<LegacyJar> jars, Map<String, ClassInfo>[] set) throws Exception {
        Set<String> owned = new java.util.HashSet<>();
        for (LegacyJar j : jars) owned.addAll(transformer.originalClassNames(j));
        PeerClasses peers = new PeerClasses();
        for (LegacyJar j : jars) peers.add(transformer.scan(j, owned));
        set[0] = peers.classes();
        return new SetAnswersHosted(transformer, LegacyVersion.V1_7_10, () -> set[0]).of(jars.get(0));
    }

    private LegacyJarTransformer transformer() {
        return new LegacyJarTransformer(new ShimIndex(Map.of()), getClass().getClassLoader());
    }

    @Test
    @SuppressWarnings("unchecked")
    void onlyWhatTheJarUsedCounts() throws Exception {
        byte[] user = type("mod/User", "lib/Base", "run"), base = type("lib/Base", "java/lang/Object", "inherited"), other = type("other/Thing", "java/lang/Object", "x");
        Map<String, ClassInfo>[] set = new Map[1];
        LegacyJarTransformer first = transformer();
        LegacyJar mod = jar("mod.jar", user);
        var answers = launch(first, List.of(mod, jar("lib.jar", base), jar("other.jar", other)), set);
        TranslationDeps deps = new TranslationDeps(answers);
        Path out = dir.resolve("out.jar"), file = dir.resolve("out.jar.deps.txt");
        deps.during(() -> first.transform(mod, out, deps.peers(set[0])));
        assertFalse(deps.whole());
        deps.write(file, new byte[] {1}, true);
        assertTrue(TranslationDeps.sameSet(file, new byte[] {1}));
        assertFalse(TranslationDeps.sameSet(file, new byte[] {2}));
        assertNull(TranslationDeps.mismatch(file, answers, new byte[] {1}), "the set it was made in");

        assertNull(changed(file, List.of(jar("mod.jar", user), jar("lib.jar", base))), "a jar it never asked about is gone");
        assertNull(changed(file, List.of(jar("mod.jar", user), jar("lib.jar", base), jar("other.jar", type("other/Thing", "java/lang/Object", "y")))), "or another one");
        assertNotNull(changed(file, List.of(jar("mod.jar", user), jar("other.jar", other))), "its library is gone");
        assertNotNull(changed(file, List.of(jar("mod.jar", user), jar("lib.jar", type("lib/Base", "java/lang/Object", "inherited", "more")))), "its library changed");
        assertEquals("self ", changed(file, List.of(jar("mod.jar", type("mod/User", "lib/Base", "run", "again")), jar("lib.jar", base))),
                "its own classes changed (what a coremod of the set does)");

        TranslationDeps.holdsFor(file, new byte[] {2});
        assertTrue(TranslationDeps.sameSet(file, new byte[] {2}));
        assertNull(TranslationDeps.mismatch(file, answers, new byte[] {2}), "the answers stay in the file");
    }

    @Test
    void whatTheSetDecidedAboutTheJarCounts() throws Exception {
        byte[] user = type("mod/User", "java/lang/Object", "run");
        Path file = translated(user, List.of());
        LegacyJar same = jar("mod.jar", user), off = jar("mod.jar", user);
        assertNull(changed(file, List.of(same)));
        off.coreModContainsMod = true;
        assertEquals("self ", changed(file, List.of(off)), "a library whose coremod is on or off in this set");
        LegacyJar taken = jar("mod.jar", user);
        var decl = new org.kylebeep.legacyconnector.loader.LegacyModDecl();
        decl.legacyId = decl.name = "Mod";
        decl.mainClass = "mod.User";
        decl.version = "1";
        taken.mods.add(decl);
        assertEquals("self ", changed(file, List.of(taken)), "a declaration there or taken out");
    }

    /** The access transformer of any jar of the set, also of another version's and without a coremod, is applied to every jar's classes. */
    @Test
    void anotherJarsAccessTransformerCounts() throws Exception {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "mod/User", null, "java/lang/Object", null);
        w.visitField(Opcodes.ACC_PRIVATE, "hidden", "I", null, null).visitEnd();
        w.visitEnd();
        Path file = translated(w.toByteArray(), List.of());
        assertNull(widened(file, w.toByteArray(), "public other.Thing x"));
        assertEquals("self ", widened(file, w.toByteArray(), "public mod.User hidden"));
    }

    @SuppressWarnings("unchecked")
    private String widened(Path file, byte[] mod, String line) throws Exception {
        Path other = dir.resolve("other" + n++ + ".jar");
        try (var out = new JarOutputStream(Files.newOutputStream(other))) {
            out.putNextEntry(new JarEntry("META-INF/other_at.cfg"));
            out.write(line.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            out.closeEntry();
        }
        LegacyJar widens = new LegacyJar(other);
        widens.version = LegacyVersion.V1_12_2;
        widens.accessTransformer = "other_at.cfg";
        LegacyJarTransformer transformer = transformer().accessTransformers(LegacyAccessTransformers.of(List.of(widens)));
        return TranslationDeps.mismatch(file, launch(transformer, List.of(jar("mod.jar", mod)), new Map[1]), new byte[] {9});
    }

    @Test
    void aFieldACoremodAddsCountsForTheClassesThatNameIt() throws Exception {
        String game = "net/minecraft/block/Block", version = LegacyVersion.V1_7_10.id();
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, "mod/User", null, "java/lang/Object", null);
        var v = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "read", "(Llib/Base;)I", null, null);
        v.visitCode();
        v.visitVarInsn(Opcodes.ALOAD, 0);
        v.visitFieldInsn(Opcodes.GETFIELD, "lib/Base", "addedByCoremod", "I");
        v.visitInsn(Opcodes.IRETURN);
        v.visitMaxs(1, 1);
        v.visitEnd();
        w.visitEnd();
        byte[] user = w.toByteArray(), plain = type("mod/User", "java/lang/Object", "run");
        byte[] over = type("lib/Base", game), apart = type("lib/Base", "java/lang/Object");
        try {
            Path reads = translated(user, List.of(over)), none = translated(plain, List.of(over));
            var before = new org.objectweb.asm.tree.ClassNode();
            before.name = game;
            var after = new org.objectweb.asm.tree.ClassNode();
            after.name = game;
            after.fields.add(new org.objectweb.asm.tree.FieldNode(Opcodes.ACC_PUBLIC, "addedByCoremod", "I", null, null));
            CoremodAdditionMixins.record(version, List.of(new CoremodHookScan.Change("t", game, false, before, after)));
            assertNotNull(changed(reads, List.of(jar("mod.jar", user), jar("lib.jar", over))), "the field came with a coremod");
            assertNull(changed(none, List.of(jar("mod.jar", plain), jar("lib.jar", over))), "a jar that does not name it");
            Path with = translated(user, List.of(over));
            assertNull(changed(with, List.of(jar("mod.jar", user), jar("lib.jar", over))));
            assertNotNull(changed(with, List.of(jar("mod.jar", user), jar("lib.jar", apart))), "the library's class is no block any more");
        } finally {
            CoremodAdditionMixins.record(version, List.of());
        }
    }

    /** Translates {@code mod.jar} beside the libraries and returns its dependency file. */
    @SuppressWarnings("unchecked")
    private Path translated(byte[] mod, List<byte[]> libs) throws Exception {
        Map<String, ClassInfo>[] set = new Map[1];
        LegacyJarTransformer transformer = transformer();
        List<LegacyJar> jars = new java.util.ArrayList<>(List.of(jar("mod.jar", mod)));
        for (byte[] lib : libs) jars.add(jar("lib.jar", lib));
        TranslationDeps deps = new TranslationDeps(launch(transformer, jars, set));
        Path out = dir.resolve("out" + n + ".jar"), file = dir.resolve("out" + n + ".deps.txt");
        deps.during(() -> transformer.transform(jars.get(0), out, deps.peers(set[0])));
        assertFalse(deps.whole());
        deps.write(file, new byte[] {1}, true);
        return file;
    }

    @SuppressWarnings("unchecked")
    private String changed(Path file, List<LegacyJar> jars) throws Exception {
        Map<String, ClassInfo>[] set = new Map[1];
        return TranslationDeps.mismatch(file, launch(transformer(), jars, set), new byte[] {9});
    }

    @Test
    void aTranslationThatReadTheWholeSetStaysWithIt() throws Exception {
        TranslationDeps deps = new TranslationDeps((kind, question) -> "-");
        deps.during(() -> {
            TranslationDeps.readWhole("test");
            return null;
        });
        Path file = dir.resolve("whole.deps.txt");
        deps.write(file, new byte[] {1}, true);
        TranslationDeps.holdsFor(file, new byte[] {2});
        assertTrue(TranslationDeps.sameSet(file, new byte[] {1}));
        assertFalse(TranslationDeps.sameSet(file, new byte[] {2}));
        assertNotNull(TranslationDeps.mismatch(file, (kind, question) -> "-", new byte[] {2}));
    }
}
