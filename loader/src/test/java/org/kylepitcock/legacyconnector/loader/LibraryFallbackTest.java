package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylepitcock.legacyconnector.loader.transform.NativeClasses1201;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/** The code-only detector and the automatic side-by-side fallback for libraries that have a native 1.21.1 build (synthetic jars). */
class LibraryFallbackTest {
    private static final String LIB = "net/example/kuma/Api";

    @AfterEach
    void reset() {
        NativeClasses1201.setJars(List.of());
        NativeLibraries1201.setIsolated(Set.of());
    }

    /** A class with one static no-arg void method per name; {@code mentions} are class names that end up in its constant pool (a field type each). */
    private static byte[] cls(String name, List<String> methods, List<String> mentions) {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        for (String m : methods) {
            MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, m, "()V", null, null);
            mv.visitCode();
            mv.visitInsn(Opcodes.RETURN);
            mv.visitMaxs(0, 0);
            mv.visitEnd();
        }
        int i = 0;
        for (String c : mentions) cw.visitField(Opcodes.ACC_PUBLIC, "f" + i++, "L" + c + ";", null, null).visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    /** A mod class that calls LIB.name()V. */
    private static byte[] caller(String name, String method) {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        MethodVisitor mv = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "run", "()V", null, null);
        mv.visitCode();
        mv.visitMethodInsn(Opcodes.INVOKESTATIC, LIB, method, "()V", false);
        mv.visitInsn(Opcodes.RETURN);
        mv.visitMaxs(0, 0);
        mv.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static Path jar(Path dir, String name, Map<String, byte[]> entries) throws IOException {
        Path p = dir.resolve(name);
        try (OutputStream o = Files.newOutputStream(p); ZipOutputStream z = new ZipOutputStream(o)) {
            for (var e : entries.entrySet()) {
                z.putNextEntry(new ZipEntry(e.getKey()));
                z.write(e.getValue());
                z.closeEntry();
            }
        }
        return p;
    }

    private static LegacyJar legacy(Path path, String id) {
        LegacyJar j = new LegacyJar(path);
        j.version = LegacyVersion.V1_20_1;
        LegacyModDecl m = new LegacyModDecl();
        m.legacyId = id;
        m.mainClass = "org/example/Main";
        j.mods.add(m);
        return j;
    }

    private static Path libJar(Path dir, List<String> mentions) throws IOException {
        return jar(dir, "kuma.jar", new TreeMap<>(Map.of(LIB + ".class", cls(LIB, List.of("old"), mentions))));
    }

    private static Path dependentJar(Path dir) throws IOException {
        String toml = "[[mods]]\nmodId=\"dep\"\n[[dependencies.dep]]\nmodId=\"kuma_api\"\nmandatory=true\n";
        return jar(dir, "dep.jar", new TreeMap<>(Map.of("org/example/dep/Dep.class", caller("org/example/dep/Dep", "old"),
                "META-INF/mods.toml", toml.getBytes(StandardCharsets.UTF_8))));
    }

    private static void nativeBuild(Path dir, String method) throws IOException {
        NativeClasses1201.setJars(List.of(jar(dir, "native-kuma.jar", new TreeMap<>(Map.of(LIB + ".class", cls(LIB, List.of(method), List.of()))))));
    }

    @Test
    void detectorFindsRegistryNetworkCapabilityAndMixinEvidence(@TempDir Path dir) throws IOException {
        assertTrue(LibraryState1201.classify(libJar(dir, List.of())).codeOnly());
        Path reg = jar(dir, "r.jar", Map.of("a/B.class", cls("a/B", List.of(), List.of("net/minecraftforge/registries/DeferredRegister"))));
        LibraryState1201.State s = LibraryState1201.classify(reg);
        assertFalse(s.codeOnly());
        assertTrue(s.evidence().get(0).startsWith("registry: a/B"));
        assertFalse(LibraryState1201.classify(jar(dir, "n.jar", Map.of("a/B.class", cls("a/B", List.of(), List.of("net/minecraftforge/network/simple/SimpleChannel"))))).codeOnly());
        assertFalse(LibraryState1201.classify(jar(dir, "c.jar", Map.of("a/B.class", cls("a/B", List.of(), List.of("net/minecraftforge/common/capabilities/CapabilityManager"))))).codeOnly());
        assertFalse(LibraryState1201.classify(jar(dir, "m.jar", Map.of("x.mixins.json", "{\"package\":\"a\",\"mixins\":[\"M\"]}".getBytes(StandardCharsets.UTF_8)))).codeOnly());
        assertTrue(LibraryState1201.classify(jar(dir, "e.jar", Map.of("x.mixins.json", "{\"package\":\"a\",\"mixins\":[]}".getBytes(StandardCharsets.UTF_8)))).codeOnly(), "an empty mixin config targets nothing");
    }

    @Test
    void codeOnlyLibraryRunsSideBySideWhenTheNativeBuildLacksAReference(@TempDir Path dir) throws IOException {
        nativeBuild(dir, "neu"); // the native API renamed old() to neu()
        LegacyJar lib = legacy(libJar(dir, List.of()), "kuma_api");
        LegacyJar dep = legacy(dependentJar(dir), "dep");
        SideBySidePlanner.Result r = SideBySidePlanner.plan(List.of(lib, dep), Set.of("kuma_api"), new Properties(), List.of());
        assertNotNull(r.plan().unit(LegacyVersion.V1_20_1, "kuma_api"));
        assertEquals("kuma_api_l1201", lib.mods.get(0).fmlId());
        assertTrue(r.notes().get(lib).contains("code only"), r.notes().get(lib));
        assertTrue(r.notes().get(lib).contains("dep.jar"));
        assertNull(NativeLibraries1201.replacing(lib, Set.of("kuma_api")), "the isolated copy is loaded, not skipped");
    }

    @Test
    void codeOnlyLibraryStaysBridgedWhenEveryReferenceLinks(@TempDir Path dir) throws IOException {
        nativeBuild(dir, "old");
        LegacyJar lib = legacy(libJar(dir, List.of()), "kuma_api");
        LegacyJar dep = legacy(dependentJar(dir), "dep");
        SideBySidePlanner.Result r = SideBySidePlanner.plan(List.of(lib, dep), Set.of("kuma_api"), new Properties(), List.of());
        assertNull(r.plan().unit(LegacyVersion.V1_20_1, "kuma_api"));
        assertNotNull(NativeLibraries1201.replacing(lib, Set.of("kuma_api")));
    }

    @Test
    void statefulLibraryStaysBridgedEvenWithMissingReferences(@TempDir Path dir) throws IOException {
        nativeBuild(dir, "neu");
        LegacyJar lib = legacy(libJar(dir, List.of("net/minecraftforge/registries/DeferredRegister")), "kuma_api");
        LegacyJar dep = legacy(dependentJar(dir), "dep");
        SideBySidePlanner.Result r = SideBySidePlanner.plan(List.of(lib, dep), Set.of("kuma_api"), new Properties(), List.of());
        assertNull(r.plan().unit(LegacyVersion.V1_20_1, "kuma_api"), "a library that registers content is never run twice");
    }

    @Test
    void absentCopyGetsAReportNote(@TempDir Path dir) throws IOException {
        nativeBuild(dir, "neu");
        LegacyJar dep = legacy(dependentJar(dir), "dep");
        SideBySidePlanner.Result r = SideBySidePlanner.plan(List.of(dep), Set.of("kuma_api"), new Properties(), List.of());
        assertTrue(r.notes().get(dep).contains("installing the 1.20.1 copy"), String.valueOf(r.notes().get(dep)));
    }

    @Test
    void tableFlagsOverrideTheDetector() {
        assertEquals("codeonly", NativeLibraries1201.flags("sideBySide, codeOnly").contains("codeonly") ? "codeonly" : "");
        assertTrue(NativeLibraries1201.flags("stateful").contains("stateful"));
    }
}
