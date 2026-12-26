package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;
import java.util.jar.JarOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * {@code getTileData()} of Forge up to 1.18.2, declared by a mod's own interface too (Mantle). The interface and its callers keep the name, which the runtime's
 * block entity answers (BlockEntityTileData1182Mixin) with getPersistentData(); a mod's block entity that has the method itself must be found there.
 */
class TileDataOfAnInterface1182Test {
    private static final String TAG = "()Lnet/minecraft/nbt/CompoundTag;", GAME = "net/minecraft/world/level/block/entity/BlockEntity";

    private static byte[] cls(int access, String name, String superName, String[] interfaces, MethodNode... methods) {
        ClassNode n = new ClassNode();
        n.visit(Opcodes.V17, access, name, null, superName, interfaces);
        for (MethodNode m : methods) n.methods.add(m);
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        n.accept(w);
        return w.toByteArray();
    }

    private static MethodNode asks(String owner, boolean isInterface) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "ask", "(L" + owner + ";)Ljava/lang/Object;", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new MethodInsnNode(isInterface ? Opcodes.INVOKEINTERFACE : Opcodes.INVOKEVIRTUAL, owner, "getTileData", TAG, isInterface));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        return m;
    }

    private static List<String> names(JarFile jar, String cls) throws Exception {
        ClassNode n = new ClassNode();
        try (var in = jar.getInputStream(jar.getJarEntry(cls + ".class"))) {
            new ClassReader(in).accept(n, 0);
        }
        List<String> out = new ArrayList<>();
        for (MethodNode m : n.methods) {
            if (m.desc.equals(TAG)) out.add("has " + m.name);
            for (var i : m.instructions) if (i instanceof MethodInsnNode c && c.desc.endsWith("CompoundTag;")) out.add("asks " + c.name);
        }
        return out;
    }

    @Test
    void theInterfaceKeepsItsNameAndTheTilesOwnMethodAnswersIt(@TempDir Path dir) throws Exception {
        MethodNode declared = new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "getTileData", TAG, null, null);
        MethodNode own = new MethodNode(Opcodes.ACC_PUBLIC, "getTileData", TAG, null, null);
        own.instructions.add(new InsnNode(Opcodes.ACONST_NULL));
        own.instructions.add(new InsnNode(Opcodes.ARETURN));
        Map<String, byte[]> classes = new LinkedHashMap<>();
        classes.put("x/Retextured", cls(Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT, "x/Retextured", "java/lang/Object", null, declared));
        classes.put("x/Tile", cls(Opcodes.ACC_PUBLIC, "x/Tile", GAME, new String[] {"x/Retextured"}));
        classes.put("x/OwnTile", cls(Opcodes.ACC_PUBLIC, "x/OwnTile", GAME, new String[] {"x/Retextured"}, own));
        classes.put("x/ByInterface", cls(Opcodes.ACC_PUBLIC, "x/ByInterface", "java/lang/Object", null, asks("x/Retextured", true)));
        classes.put("x/ByTile", cls(Opcodes.ACC_PUBLIC, "x/ByTile", "java/lang/Object", null, asks("x/OwnTile", false)));
        Path input = dir.resolve("in.jar"), output = dir.resolve("out.jar");
        try (var out = new JarOutputStream(Files.newOutputStream(input))) {
            for (var e : classes.entrySet()) {
                out.putNextEntry(new JarEntry(e.getKey() + ".class"));
                out.write(e.getValue());
            }
        }
        LegacyJar legacy = new LegacyJar(input);
        legacy.version = LegacyVersion.V1_20_1;
        legacy.sourceVersion = LegacyVersion.V1_18_2;
        Forge1201Transformer t = new Forge1201Transformer(ShimIndex.empty());
        t.useSourceOf(legacy);
        t.transform(legacy, output, Map.of());
        try (JarFile jar = new JarFile(output.toFile())) {
            assertEquals(List.of("has getTileData"), names(jar, "x/Retextured"));
            assertEquals(List.of("asks getTileData"), names(jar, "x/ByInterface"));
            // the tile's own method and the calls on it go together, under a name the interface's caller reaches: its own or the one the runtime asks
            List<String> has = names(jar, "x/OwnTile"), asks = names(jar, "x/ByTile");
            assertEquals(has.get(0).substring(4), asks.get(0).substring(5), has + " " + asks);
        }
    }
}
