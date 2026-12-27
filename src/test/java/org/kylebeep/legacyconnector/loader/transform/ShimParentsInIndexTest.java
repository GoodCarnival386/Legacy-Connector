package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.TreeSet;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.kylebeep.legacyconnector.loader.shim.ShimIndexGenerator;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

/**
 * The index of this very build knows every parent a shim class has in the layer. With one missing, the linker takes any member the shim class lacks for
 * "perhaps that parent's": it is not sent to the version's facade, not stubbed and not reported, and the mod ends in a NoSuchMethodError
 * ({@code World.getBlockId} of every 1.6.4 mod, once {@code World} had got an interface of the layer).
 */
class ShimParentsInIndexTest implements Opcodes {
    private static final String LAYER = "org/kylebeep/legacyconnector/";

    @TempDir Path temp;

    private static ShimIndex index() throws IOException {
        var in = ShimParentsInIndexTest.class.getClassLoader().getResourceAsStream(ShimIndex.RESOURCE);
        assertNotNull(in, "the shim index of this build is on the test class path");
        return ShimIndex.read(in);
    }

    @Test
    void everyParentInTheLayerIsIndexed() throws IOException {
        ShimIndex index = index();
        assertTrue(index.size() > 1000, "classes in the index: " + index.size());
        var missing = new TreeSet<String>();
        for (ClassInfo c : index.all()) {
            for (String parent : c.interfaces) if (parent.startsWith(LAYER) && !index.contains(parent)) missing.add(parent + " of " + c.name);
            if (c.superName != null && c.superName.startsWith(LAYER) && !index.contains(c.superName)) missing.add(c.superName + " of " + c.name);
        }
        assertEquals(new TreeSet<String>(), missing);
    }

    /** Only the index and the JDK, which is what the loader sees of the layer in the game. */
    @Test
    void aMemberTheWorldsLackIsKnownToBeMissing() throws IOException {
        ShimIndex index = index();
        for (LegacyVersion version : new LegacyVersion[] {LegacyVersion.V1_7_10, LegacyVersion.V1_12_2}) {
            var hierarchy = new Hierarchy(index, ClassLoader.getPlatformClassLoader(), Map.of(), version);
            for (String world : new String[] {"World", "WorldServer"}) {
                String name = version.shimPrefix() + "net/minecraft/world/" + world;
                assertEquals(Hierarchy.Lookup.MISSING_MEMBER, hierarchy.resolveMethod(name, "noVersionHadThis", "()V"), name);
                assertEquals(Hierarchy.Lookup.MISSING_MEMBER, hierarchy.resolveField(name, "noVersionHadThis", "I"), name);
            }
        }
    }

    /** Every class of the shim a mod can name, with parents in the layer, the game (the 1.7.10 PacketBuffer) or a library. */
    @Test
    void aMissingMemberIsNeverPerhapsAParents() throws IOException {
        ShimIndex index = index();
        var unsure = new TreeSet<String>();
        int asked = 0;
        var versions = new java.util.HashMap<String, Hierarchy>();
        for (LegacyVersion version : LegacyVersion.values()) {
            if (version.shimPrefix() != null) versions.computeIfAbsent(version.shimPrefix(), p -> new Hierarchy(index, ClassLoader.getPlatformClassLoader(), Map.of(), version));
        }
        for (ClassInfo c : index.all()) {
            if (!ShimIndexGenerator.linkedByOldMods(c.name)) continue;
            String prefix = c.name.substring(0, c.name.indexOf('/', ShimIndexGenerator.SHIM_ROOT.length()) + 1);
            Hierarchy hierarchy = versions.get(prefix);
            if (hierarchy == null) hierarchy = versions.get(LegacyVersion.V1_7_10.shimPrefix());
            asked++;
            if (hierarchy.resolveMethod(c.name, "noVersionHadThis", "()V") != Hierarchy.Lookup.MISSING_MEMBER) unsure.add(c.name + " (method)");
            if (hierarchy.resolveField(c.name, "noVersionHadThis", "I") != Hierarchy.Lookup.MISSING_MEMBER) unsure.add(c.name + " (field)");
        }
        assertTrue(asked > 1000, "classes asked: " + asked);
        assertEquals(new TreeSet<String>(), unsure);
        String buffer = LegacyVersion.V1_7_10.shimPrefix() + "net/minecraft/network/PacketBuffer";
        assertEquals(Hierarchy.Lookup.FOUND, versions.get(LegacyVersion.V1_7_10.shimPrefix()).resolveMethod(buffer, "readableBytes", "()I"), "what the game's parent has");
        assertTrue(index.parent("net/minecraft/network/FriendlyByteBuf") != null && !index.contains("net/minecraft/network/FriendlyByteBuf"), "a parent is no shim class");
    }

    @Test
    void aBlockIdQuestionOf164ReachesTheFacade() throws IOException {
        String owner = "fixture/AsksForAnId";
        ClassWriter w = new ClassWriter(0);
        w.visit(V1_6, ACC_PUBLIC, owner, null, "java/lang/Object", null);
        var m = w.visitMethod(ACC_PUBLIC | ACC_STATIC, "ask", "(Lnet/minecraft/world/World;)I", null, null);
        m.visitCode();
        m.visitVarInsn(ALOAD, 0);
        for (int i = 0; i < 3; i++) m.visitInsn(ICONST_1);
        m.visitMethodInsn(INVOKEVIRTUAL, "net/minecraft/world/World", "getBlockId", "(III)I", false);
        m.visitInsn(IRETURN);
        m.visitMaxs(4, 1);
        m.visitEnd();
        w.visitEnd();
        Path in = temp.resolve("ids.jar");
        Path out = temp.resolve("out.jar");
        try (var jar = new JarOutputStream(Files.newOutputStream(in))) {
            jar.putNextEntry(new JarEntry(owner + ".class"));
            jar.write(w.toByteArray());
            jar.closeEntry();
        }
        var jar = new LegacyJar(in);
        jar.version = LegacyVersion.V1_6_4;
        new LegacyJarTransformer(index(), ClassLoader.getPlatformClassLoader()).transform(jar, out, Map.of());
        var calls = new TreeSet<String>();
        try (JarFile translated = new JarFile(out.toFile())) {
            var node = new ClassNode();
            new ClassReader(translated.getInputStream(translated.getEntry(owner + ".class")).readAllBytes()).accept(node, 0);
            for (var method : node.methods) for (var insn : method.instructions) {
                if (insn instanceof MethodInsnNode call && call.name.equals("getBlockId")) calls.add(call.getOpcode() + " " + call.owner);
            }
        }
        assertEquals(1, calls.size(), calls.toString());
        assertTrue(calls.first().startsWith(INVOKESTATIC + " " + LegacyVersion.V1_6_4.shimPrefix() + "facade/net/minecraft/world/"), calls.toString());
    }
}
