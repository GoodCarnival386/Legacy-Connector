package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Consumer;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.CleanupMode;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A hook library reads its hook classes as files and leaves out the hooks marked for the other side. One that adds subtypes to an item's listing is marked
 * client-only, since only a client asked for the list; the layer asks on both sides, so a dedicated server had fewer items than its clients.
 */
class ListingHooksTest {
    private static final String GIVEN = "legacyconnector.test.listingHooks";
    private static final String OLD = "cpw/mods/fml/relauncher/", NEW = "net/minecraftforge/fml/relauncher/";
    private static final String LISTING = "(Lnet/minecraft/block/Block;Lnet/minecraft/item/Item;Lnet/minecraft/creativetab/CreativeTabs;Ljava/util/List;)V";

    private static MethodNode hook(String fml, String name, String target, String desc, boolean usesClient) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, name, desc, null, null);
        AnnotationNode side = new AnnotationNode("L" + fml + "SideOnly;");
        side.visitEnum("value", "L" + fml + "Side;", "CLIENT");
        AnnotationNode hook = new AnnotationNode("Lsome/hooks/Hook;");
        if (target != null) hook.visit("targetMethod", target);
        m.visibleAnnotations = new ArrayList<>(List.of(side, hook));
        if (usesClient) m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "net/minecraft/client/Minecraft", "func_71410_x", "()Lnet/minecraft/client/Minecraft;", false));
        if (usesClient) m.instructions.add(new InsnNode(Opcodes.POP));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = 1;
        m.maxLocals = 4;
        return m;
    }

    private static ClassNode hooks(String fml) {
        ClassNode c = new ClassNode();
        c.version = Opcodes.V1_8;
        c.access = Opcodes.ACC_PUBLIC;
        c.name = "my/Hooks";
        c.superName = "java/lang/Object";
        c.methods.add(hook(fml, "getSubBlocks", null, LISTING, false));
        c.methods.add(hook(fml, "moreLenses", "getSubItems", LISTING, false));
        c.methods.add(hook(fml, "oldNames", "func_149666_a", LISTING, false));
        c.methods.add(hook(fml, "getSubItems", null, LISTING, true));
        c.methods.add(hook(fml, "getIcon", null, "(II)V", false));
        c.methods.add(hook(fml, "drawing", "renderItem", "(II)V", false));
        return c;
    }

    private static byte[] write(ClassNode c) {
        ClassWriter w = new ClassWriter(0);
        c.accept(w);
        return w.toByteArray();
    }

    /** The methods still marked with a side, as a hook library sees them. */
    private static Set<String> marked(byte[] bytes) {
        ClassNode c = new ClassNode();
        new ClassReader(bytes).accept(c, 0);
        Set<String> out = new TreeSet<>();
        for (MethodNode m : c.methods)
            if (m.visibleAnnotations != null && m.visibleAnnotations.stream().anyMatch(a -> a.desc.endsWith("/SideOnly;"))) out.add(m.name);
        return out;
    }

    private static final Set<String> ALL = Set.of("getSubBlocks", "moreLenses", "oldNames", "getSubItems", "getIcon", "drawing");
    /** What draws, and what names a client class, a server cannot run. */
    private static final Set<String> CLIENT = Set.of("getSubItems", "getIcon", "drawing");

    @Test
    void serverAndUnrelatedMarkersAreNotRemoved() {
        for (String fml : List.of(OLD, NEW, "some/relauncher/")) {
            ClassNode c = hooks(fml);
            c.methods.removeIf(m -> !m.name.equals("moreLenses"));
            AnnotationNode side = c.methods.getFirst().visibleAnnotations.getFirst();
            if (!fml.equals("some/relauncher/")) ((String[]) side.values.get(1))[1] = "SERVER";
            assertEquals(Set.of("moreLenses"), marked(ListingHooks.forServer(write(c))));
        }
    }

    @Test
    void aServersHookLibraryIsShownTheHooksOfSubtypeListings(@TempDir(cleanup = CleanupMode.NEVER) Path dir) throws Exception {
        for (byte[] seen : read(dir, "SERVER", LegacyVersion.V1_7_10)) assertEquals(CLIENT, marked(seen));
    }

    @Test
    void aClientsHookLibraryIsShownTheFileAsItIs(@TempDir(cleanup = CleanupMode.NEVER) Path dir) throws Exception {
        for (byte[] seen : read(dir, "CLIENT", LegacyVersion.V1_7_10)) assertEquals(ALL, marked(seen));
    }

    @Test
    void a1122ServersHookLibraryToo(@TempDir(cleanup = CleanupMode.NEVER) Path dir) throws Exception {
        for (byte[] seen : read(dir, "SERVER", LegacyVersion.V1_12_2)) assertEquals(CLIENT, marked(seen));
        String shim = "legacyconnector/v1_12_2/";
        ClassNode c = hooks(shim + NEW);
        SideOnlyStripper.apply(c, shim, "SERVER");
        assertEquals(6, c.methods.size(), "1.12.2 loses client-only methods with client types in their signature only");
    }

    /** The hook the library puts in is called on the server: its method has to be there. */
    @Test
    void theHooksAServerIsShownStayInTheTranslatedClass() {
        ClassNode c = hooks(OLD);
        SideOnlyStripper.apply(c, "", "SERVER");
        Set<String> names = new TreeSet<>();
        for (MethodNode m : c.methods) names.add(m.name);
        assertEquals(Set.of("getSubBlocks", "moreLenses", "oldNames", "getSubItems"), names);
    }

    /** The hook class as a coremod reads it: as a resource of its class loader, and through LaunchWrapper's getClassBytes. */
    private static List<byte[]> read(Path dir, String side, LegacyVersion version) throws Exception {
        List<byte[]> seen = new ArrayList<>();
        Consumer<Object> sink = o -> {
            try (InputStream in = o instanceof InputStream stream ? stream : null) {
                seen.add(in != null ? in.readAllBytes() : (byte[]) o);
            } catch (java.io.IOException e) {
                throw new java.io.UncheckedIOException(e);
            }
        };
        System.getProperties().put(GIVEN, sink);
        String fml = version == LegacyVersion.V1_12_2 ? NEW : OLD;
        try {
            Path file = dir.resolve("my.jar");
            try (ZipOutputStream zip = new ZipOutputStream(Files.newOutputStream(file))) {
                for (var e : java.util.Map.of("my/Plugin", plugin(fml), "my/Transformer", transformer(), "my/Hooks", write(hooks(fml))).entrySet()) {
                    zip.putNextEntry(new ZipEntry(e.getKey() + ".class"));
                    zip.write(e.getValue());
                }
            }
            LegacyJar jar = new LegacyJar(file);
            jar.version = version;
            jar.coreModClass = "my.Plugin";
            var transformers = LegacyCoreModTransformers.load(List.of(jar), Files.createDirectories(dir.resolve("cache")), dir, side,
                    Files.createDirectories(dir.resolve("runtime")), version);
            assertEquals(List.of("my.Transformer"), transformers.names());
            seen.clear();
            ClassWriter any = type("my/Any", null);
            any.visitEnd();
            transformers.apply("my/Any", any.toByteArray());
        } finally {
            System.getProperties().remove(GIVEN);
        }
        assertEquals(2, seen.size(), "read twice");
        for (byte[] b : seen) assertNotNull(b);
        return seen;
    }

    private static ClassWriter type(String name, String iface) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_FRAMES);
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", iface == null ? null : new String[] {iface});
        MethodVisitor c = w.visitMethod(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        c.visitCode();
        c.visitVarInsn(Opcodes.ALOAD, 0);
        c.visitMethodInsn(Opcodes.INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        c.visitInsn(Opcodes.RETURN);
        c.visitMaxs(0, 0);
        c.visitEnd();
        return w;
    }

    private static byte[] plugin(String fml) {
        ClassWriter w = type("my/Plugin", fml + "IFMLLoadingPlugin");
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, "getASMTransformerClass", "()[Ljava/lang/String;", null, null);
        m.visitCode();
        m.visitInsn(Opcodes.ICONST_1);
        m.visitTypeInsn(Opcodes.ANEWARRAY, "java/lang/String");
        m.visitInsn(Opcodes.DUP);
        m.visitInsn(Opcodes.ICONST_0);
        m.visitLdcInsn("my.Transformer");
        m.visitInsn(Opcodes.AASTORE);
        m.visitInsn(Opcodes.ARETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        for (String name : new String[] {"getModContainerClass", "getSetupClass", "getAccessTransformerClass"}) {
            m = w.visitMethod(Opcodes.ACC_PUBLIC, name, "()Ljava/lang/String;", null, null);
            m.visitCode();
            m.visitInsn(Opcodes.ACONST_NULL);
            m.visitInsn(Opcodes.ARETURN);
            m.visitMaxs(0, 0);
            m.visitEnd();
        }
        m = w.visitMethod(Opcodes.ACC_PUBLIC, "injectData", "(Ljava/util/Map;)V", null, null);
        m.visitCode();
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static void sink(MethodVisitor m) {
        m.visitMethodInsn(Opcodes.INVOKESTATIC, "java/lang/System", "getProperties", "()Ljava/util/Properties;", false);
        m.visitLdcInsn(GIVEN);
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/util/Properties", "get", "(Ljava/lang/Object;)Ljava/lang/Object;", false);
        m.visitTypeInsn(Opcodes.CHECKCAST, "java/util/function/Consumer");
    }

    /** Hands over the file of my.Hooks, read in both ways. */
    private static byte[] transformer() {
        ClassWriter w = type("my/Transformer", "net/minecraft/launchwrapper/IClassTransformer");
        MethodVisitor m = w.visitMethod(Opcodes.ACC_PUBLIC, "transform", "(Ljava/lang/String;Ljava/lang/String;[B)[B", null, null);
        m.visitCode();
        sink(m);
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Object", "getClass", "()Ljava/lang/Class;", false);
        m.visitLdcInsn("/my/Hooks.class");
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "java/lang/Class", "getResourceAsStream", "(Ljava/lang/String;)Ljava/io/InputStream;", false);
        m.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", "accept", "(Ljava/lang/Object;)V", true);
        sink(m);
        m.visitFieldInsn(Opcodes.GETSTATIC, "net/minecraft/launchwrapper/Launch", "classLoader", "Lnet/minecraft/launchwrapper/LaunchClassLoader;");
        m.visitLdcInsn("my.Hooks");
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "net/minecraft/launchwrapper/LaunchClassLoader", "getClassBytes", "(Ljava/lang/String;)[B", false);
        m.visitMethodInsn(Opcodes.INVOKEINTERFACE, "java/util/function/Consumer", "accept", "(Ljava/lang/Object;)V", true);
        m.visitVarInsn(Opcodes.ALOAD, 3);
        m.visitInsn(Opcodes.ARETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }
}
