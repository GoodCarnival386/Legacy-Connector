package org.kylebeep.legacyconnector.mixin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.nbt.CompoundTag;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.commons.ClassRemapper;
import org.objectweb.asm.commons.SimpleRemapper;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A mod's interface declares {@code getTileData()} and its block entities leave the answer to the game's class (Mantle's retextured tables). The method of the
 * mixin is put into a small class in place of the game's block entity, as Mixin does, and is asked through such an interface.
 */
public class BlockEntityTileData1182MixinTest {
    private static final String GAME = "net/minecraft/world/level/block/entity/BlockEntity", BASE = "test/Base";
    private static final String TAG = "()Lnet/minecraft/nbt/CompoundTag;";
    public static final CompoundTag GAMES = new CompoundTag(), MODS = new CompoundTag();

    private static ClassNode node(int access, String name, String superName, String... interfaces) {
        ClassNode n = new ClassNode();
        n.visit(Opcodes.V21, access, name, null, superName, interfaces);
        if ((access & Opcodes.ACC_INTERFACE) != 0) return n;
        MethodNode init = new MethodNode(Opcodes.ACC_PUBLIC, "<init>", "()V", null, null);
        init.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        init.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, superName, "<init>", "()V", false));
        init.instructions.add(new InsnNode(Opcodes.RETURN));
        n.methods.add(init);
        return n;
    }

    private static MethodNode answers(String name, String field) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, name, TAG, null, null);
        m.instructions.add(new FieldInsnNode(Opcodes.GETSTATIC, BlockEntityTileData1182MixinTest.class.getName().replace('.', '/'), field, "Lnet/minecraft/nbt/CompoundTag;"));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        return m;
    }

    private static ClassNode read(String name) throws Exception {
        ClassNode n = new ClassNode();
        try (InputStream in = BlockEntityTileData1182MixinTest.class.getClassLoader().getResourceAsStream(name + ".class")) {
            new ClassReader(in).accept(n, ClassReader.SKIP_DEBUG);
        }
        return n;
    }

    /** What a tile entity class answers through the mod's interface. */
    private static Object ask(boolean withMixin, MethodNode own) throws Exception {
        ClassNode face = node(Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT, "test/Retextured", "java/lang/Object");
        face.methods.add(new MethodNode(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "getTileData", TAG, null, null));
        ClassNode base = node(Opcodes.ACC_PUBLIC, BASE, "java/lang/Object");
        base.methods.add(answers("getPersistentData", "GAMES"));
        if (withMixin) {
            ClassNode mixin = new ClassNode();
            read("org/kylebeep/legacyconnector/mixin/BlockEntityTileData1182Mixin")
                    .accept(new ClassRemapper(mixin, new SimpleRemapper(Map.of(GAME, BASE))));
            for (MethodNode m : mixin.methods) if (!m.name.equals("<init>")) base.methods.add(m);
        }
        ClassNode tile = node(Opcodes.ACC_PUBLIC, "test/Tile", BASE, "test/Retextured");
        if (own != null) tile.methods.add(own);
        Map<String, byte[]> classes = new HashMap<>();
        for (ClassNode n : new ClassNode[] {face, base, tile}) {
            ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
            n.accept(w);
            classes.put(n.name.replace('/', '.'), w.toByteArray());
        }
        ClassLoader loader = new ClassLoader(BlockEntityTileData1182MixinTest.class.getClassLoader()) {
            @Override
            protected Class<?> findClass(String name) throws ClassNotFoundException {
                byte[] b = classes.get(name);
                if (b == null) throw new ClassNotFoundException(name);
                return defineClass(name, b, 0, b.length);
            }
        };
        Object made = loader.loadClass("test.Tile").getConstructor().newInstance();
        return loader.loadClass("test.Retextured").getMethod("getTileData").invoke(made);
    }

    @Test
    void aTileThatInheritsItAnswersWithTheGamesData() throws Exception {
        assertSame(GAMES, ask(true, null));
        var without = assertThrows(InvocationTargetException.class, () -> ask(false, null));
        assertTrue(without.getCause() instanceof AbstractMethodError, String.valueOf(without.getCause()));
    }

    /** The loader renames a mod's own method on a block entity to getPersistentData; one it leaves alone answers itself. */
    @Test
    void aTileThatDefinesItAnswersItself() throws Exception {
        assertSame(MODS, ask(true, answers("getPersistentData", "MODS")));
        assertSame(MODS, ask(true, answers("getTileData", "MODS")));
    }

    @Test
    void theGameHasNoSuchMethodAndTheMixinIsApplied() throws Exception {
        assertEquals(0, read(GAME).methods.stream().filter(m -> m.name.equals("getTileData")).count());
        try (InputStream in = BlockEntityTileData1182MixinTest.class.getClassLoader().getResourceAsStream("legacyconnector.mixins.json")) {
            assertTrue(new String(in.readAllBytes(), StandardCharsets.UTF_8).contains("\"BlockEntityTileData1182Mixin\""));
        }
    }
}
