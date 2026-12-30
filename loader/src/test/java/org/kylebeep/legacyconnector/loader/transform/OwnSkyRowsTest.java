package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** A 1.20.1 dimension that builds its own sky with the game's helpers, and a refmap only the mod's mixin plugin names. */
class OwnSkyRowsTest implements Opcodes {
    private static final String BUILDER = "org/kylebeep/legacyconnector/v1_20_1/migrate/CompatBufferBuilder";
    private static final String RENDERER = "net/minecraft/client/renderer/LevelRenderer";
    private static final String MESH = "Lcom/mojang/blaze3d/vertex/MeshData;";

    private static List<MethodInsnNode> migrated(MethodInsnNode call, AbstractInsnNode... arguments) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/OwnSky";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_STATIC, "sky", "(L" + RENDERER + ";L" + BUILDER + ";F)" + MESH, null, null);
        m.maxLocals = 4;
        m.maxStack = 4;
        for (AbstractInsnNode a : arguments) m.instructions.add(a);
        m.instructions.add(call);
        m.instructions.add(new InsnNode(ARETURN));
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.loadChain(ForwardStage.chainFrom("1.20.1")));
        List<MethodInsnNode> out = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c) out.add(c);
        return out;
    }

    private static void drawsOnTheTesselator(List<MethodInsnNode> calls, String name, String desc) {
        assertTrue(calls.stream().anyMatch(c -> c.owner.equals(BUILDER) && c.name.equals("tesselatorOf")));
        MethodInsnNode last = calls.get(calls.size() - 1);
        assertEquals(RENDERER + "." + name + desc, last.owner + "." + last.name + last.desc);
    }

    /** 1.20.1's buildSkyDisc set the position shader: a helper does that and then calls the game's on the builder's tesselator. */
    @Test
    void theSkyDisc() {
        List<MethodInsnNode> calls = migrated(new MethodInsnNode(INVOKESTATIC, RENDERER, "buildSkyDisc", "(L" + BUILDER + ";F)" + MESH, false),
                new VarInsnNode(ALOAD, 1), new VarInsnNode(FLOAD, 2));
        MethodInsnNode last = calls.get(calls.size() - 1);
        assertEquals("org/kylebeep/legacyconnector/v1_20_1/migrate/SkyGaps1201.buildSkyDisc(L" + BUILDER + ";F)" + MESH,
                last.owner + "." + last.name + last.desc);
    }

    @Test
    void theStars() {
        drawsOnTheTesselator(migrated(new MethodInsnNode(INVOKEVIRTUAL, RENDERER, "drawStars", "(L" + BUILDER + ";)" + MESH, false),
                new VarInsnNode(ALOAD, 0), new VarInsnNode(ALOAD, 1)), "drawStars", "(Lcom/mojang/blaze3d/vertex/Tesselator;)" + MESH);
    }

    @Test
    void aRefmapIsKnownByItsContent() {
        byte[] map = "{\"mappings\":{\"a/B\":{\"sound\":\"f_1_:La/S;\"}},\"data\":{}}".getBytes(StandardCharsets.UTF_8);
        assertTrue(Forge1201Transformer.isRefmap("META-INF/mixin/some.refmap.json", map));
        assertFalse(Forge1201Transformer.isRefmap("assets/some/notes.json", map));
        assertFalse(Forge1201Transformer.isRefmap("some.refmap.json", "[]".getBytes(StandardCharsets.UTF_8)));
    }
}
