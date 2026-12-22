package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import javax.tools.ToolProvider;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;
import org.kylepitcock.legacyconnector.loader.EmbeddedJar;
import org.kylepitcock.legacyconnector.loader.LegacyJar;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/**
 * Coremods of 1.8.9 to 1.11.2 jars that name their targets by SRG id are told they run obfuscated and are shown 1.12.2's classes in SRG names only; those
 * that write their own version's obfuscated names stay as they were (issue 704). The coremods here are made up; the vanilla jar is one class with the
 * obfuscated names of 1.12.2's ModelBiped ({@code bpx}).
 */
class SourceCoremodSrgNamesTest {
    /** Never cleaned here: the coremod class loader keeps its jars open, which Windows does not delete. */
    @TempDir(cleanup = CleanupMode.NEVER)
    static Path temp;
    private static Path vanilla;

    private static final String PLUGIN = """
            package %1$s;
            public class Plugin implements net.minecraftforge.fml.relauncher.IFMLLoadingPlugin {
                public static boolean obf;
                public String[] getASMTransformerClass() { return new String[] {"%1$s.Transformer"}; }
                public String getModContainerClass() { return null; }
                public String getSetupClass() { return null; }
                public void injectData(java.util.Map<String, Object> data) { obf = (Boolean) data.get("runtimeDeobfuscationEnabled"); }
                public String getAccessTransformerClass() { return null; }
            }
            """;

    /** %2$s: the test for a target method {@code m}; %3$s: what is done to it. */
    private static final String TRANSFORMER = """
            package %1$s;
            import org.objectweb.asm.*;
            import org.objectweb.asm.tree.*;
            public class Transformer implements net.minecraft.launchwrapper.IClassTransformer {
                public byte[] transform(String name, String transformedName, byte[] bytes) {
                    if (!transformedName.equals("net.minecraft.client.model.ModelBiped")) return bytes;
                    ClassNode c = new ClassNode();
                    new ClassReader(bytes).accept(c, 0);
                    for (MethodNode m : new java.util.ArrayList<>(c.methods)) {
                        if (!(%2$s)) continue;
                        %3$s
                    }
                    ClassWriter w = new ClassWriter(0);
                    c.accept(w);
                    return w.toByteArray();
                }
                static void hook(MethodNode m, String desc) {
                    InsnList l = new InsnList();
                    l.add(new InsnNode(Opcodes.ACONST_NULL));
                    l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "%1$s/Hooks", "pose", desc, false));
                    m.instructions.insert(l);
                    m.maxStack = 4;
                }
            }
            """;

    @BeforeAll
    static void vanillaClass() throws Exception {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "bpx", null, "java/lang/Object", null);
        // setRotationAngles, and a method of 1.12.2 whose obfuscated name is that of another method in the coremod's own version
        for (String[] m : new String[][] {{"a", "(FFFFFFLvg;)V"}, {"a", "(Z)V"}}) {
            var mv = w.visitMethod(Opcodes.ACC_PUBLIC, m[0], m[1], null, null);
            mv.visitCode();
            mv.visitInsn(Opcodes.RETURN);
            mv.visitMaxs(0, 8);
            mv.visitEnd();
        }
        w.visitEnd();
        vanilla = temp.resolve("client.jar");
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(vanilla))) {
            out.putNextEntry(new JarEntry("bpx.class"));
            out.write(w.toByteArray());
        }
    }

    private static LegacyJar coremod(String pkg, String test, String action, LegacyVersion source) throws Exception {
        Path api = temp.resolve("api.jar");
        if (!Files.exists(api)) EmbeddedJar.find("/META-INF/legacyconnector/coremod-api/1.12.2").extract(api);
        Path src = Files.createDirectories(temp.resolve("src-" + pkg));
        Path classes = Files.createDirectories(temp.resolve("classes-" + pkg));
        Path plugin = Files.writeString(src.resolve("Plugin.java"), PLUGIN.formatted(pkg));
        Path transformer = Files.writeString(src.resolve("Transformer.java"), TRANSFORMER.formatted(pkg, test, action));
        var compiler = ToolProvider.getSystemJavaCompiler();
        assertNotNull(compiler);
        assertEquals(0, compiler.run(null, null, null, "-proc:none", "-nowarn", "-cp", api + File.pathSeparator + System.getProperty("java.class.path"),
                "-d", classes.toString(), plugin.toString(), transformer.toString()));
        Path jar = temp.resolve(pkg + ".jar");
        try (JarOutputStream out = new JarOutputStream(Files.newOutputStream(jar))) {
            for (String n : List.of("Plugin", "Transformer")) {
                out.putNextEntry(new JarEntry(pkg + "/" + n + ".class"));
                out.write(Files.readAllBytes(classes.resolve(pkg).resolve(n + ".class")));
            }
        }
        LegacyJar j = new LegacyJar(jar);
        j.version = LegacyVersion.V1_12_2;
        j.sourceVersion = source;
        j.coreModClass = pkg + ".Plugin";
        return j;
    }

    private static LegacyCoreModTransformers load(LegacyJar jar) throws Exception {
        Path cache = Files.createTempDirectory(temp, "cache-");
        LegacyCoreModTransformers t = LegacyCoreModTransformers.load(List.of(jar), cache, temp, "SERVER", null, LegacyVersion.V1_12_2);
        assertFalse(t.isEmpty());
        return t;
    }

    private static List<String> hooks(LegacyJar jar) throws Exception {
        List<String> out = new ArrayList<>();
        for (var h : CoremodHookScan.hooks(CoremodHookScan.changes(load(jar), vanilla, "1.12.2"))) out.add(h.toString());
        return out;
    }

    private static final String BY_ID = "m.name.equals(Plugin.obf ? \"func_78087_a\" : \"setRotationAngles\") || m.name.equals(\"a\") && m.desc.equals(\"(Z)V\")";

    @Test
    void srgIdCoremodPatches1122sMethod() throws Exception {
        LegacyJar jar = coremod("byid", BY_ID, "hook(m, \"(Lnet/minecraft/client/renderer/VertexBuffer;)V\");", LegacyVersion.V1_10_2);
        assertTrue(SourceCoremodNames.bySrgId(jar));
        assertTrue(LegacyCoreModTransformers.obfuscatedNames(jar, true));
        List<String> hooks = hooks(jar);
        // once, at the method with the id; not at 1.12.2's own a(Z)V, and with the class name 1.12.2 has
        assertEquals(1, hooks.size(), hooks.toString());
        assertTrue(hooks.get(0).startsWith("net/minecraft/client/model/ModelBiped.func_78087_a(FFFFFFLnet/minecraft/entity/Entity;)V"), hooks.get(0));
        assertTrue(hooks.get(0).endsWith("byid/Hooks.pose(Lnet/minecraft/client/renderer/BufferBuilder;)V"), hooks.get(0));
        assertEquals(Map.of("byid.Transformer", "1.10.2"), load(jar).srgSources("1.12.2"));
    }

    @Test
    void notchWriterIsToldMcpNames() throws Exception {
        LegacyJar jar = coremod("writer", "m.name.equals(\"a\") || m.desc.startsWith(\"(FFFFFF\")",
                "c.fields.add(new FieldNode(1, \"told\", Plugin.obf ? \"Lbuh;\" : \"Lnet/minecraft/client/renderer/entity/RenderPlayer;\", null, null)); break;", LegacyVersion.V1_9_4);
        assertFalse(SourceCoremodNames.bySrgId(jar));
        var changes = CoremodHookScan.changes(load(jar), vanilla, "1.12.2");
        assertEquals(1, changes.size());
        assertTrue(changes.get(0).obfuscated(), "still shown the obfuscated class first");
        assertEquals("Lnet/minecraft/client/renderer/entity/RenderPlayer;", changes.get(0).after().fields.get(0).desc);
    }

    @Test
    void patchWithOwnNotchNamesIsLeftOut() throws Exception {
        LegacyJar jar = coremod("mixed", BY_ID, "hook(m, Plugin.obf ? \"(Lbuh;)V\" : \"(Ljava/lang/Object;)V\");", LegacyVersion.V1_9_4);
        assertTrue(SourceCoremodNames.bySrgId(jar));
        assertEquals(List.of(), hooks(jar));
    }

    @Test
    void nativeCoremodSeesBothForms() throws Exception {
        LegacyJar jar = coremod("plain", BY_ID, "hook(m, \"(Ljava/lang/Object;)V\");", null);
        assertFalse(SourceCoremodNames.bySrgId(jar));
        List<String> hooks = hooks(jar);
        assertEquals(1, hooks.size(), hooks.toString());
        assertFalse(hooks.get(0).contains("func_78087_a"), hooks.get(0));
        assertTrue(load(jar).srgSources("1.12.2").isEmpty());
    }

    @Test
    void criterion() {
        // a target known by three names; ids in a list; only obfuscated names; mostly obfuscated names
        assertTrue(SourceCoremodNames.bySrgId(List.of("setRotationAngles", "func_78087_a", "a", "(FFFFFFLnet/minecraft/entity/Entity;)V", "(FFFFFFLrw;)V")));
        assertTrue(SourceCoremodNames.bySrgId(List.of("(Ljava/util/List;)V", "func_175708_f,func_175670_e")));
        assertFalse(SourceCoremodNames.bySrgId(List.of("buh", "(Lbtv;)Z", "field_147037_w")));
        assertFalse(SourceCoremodNames.bySrgId(List.of("func_180548_c", "(Lbnk;)V", "(Lbln;Ljava/lang/String;)V", "(Lgl;)V")));
    }

    @Test
    void notesSayWhichIsWhich() throws Exception {
        LegacyJar byId = coremod("noted", BY_ID, "hook(m, \"(Ljava/lang/Object;)V\");", LegacyVersion.V1_11_2);
        List<String> log = SourceCoremodNotes.apply(List.of(byId));
        assertTrue(log.get(0).contains("replayed"), log.get(0));
        assertTrue(byId.notes.get(0).contains("replayed"), byId.notes.get(0));
    }
}
