package org.kylebeep.legacyconnector.mixin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** The first person arm's hook stands on the draw of the sleeve ({@code renderHand}'s second model part), never on the arm's own. */
class PlayerRendererLegacySleeveMixinTest {
    @Test
    void theHookedCallDrawsTheSleeve() throws IOException {
        ClassNode renderer = InjectorTargetsKeepThisTest.read(InjectorTargetsKeepThisTest.classBytes("net/minecraft/client/renderer/entity/player/PlayerRenderer"));
        MethodNode hand = renderer.methods.stream().filter(m -> m.name.equals("renderHand")).findFirst().orElseThrow();
        // the slots of the two model parts among the arguments: the arm, then the sleeve
        List<Integer> parts = new ArrayList<>();
        int slot = 1;
        for (Type t : Type.getArgumentTypes(hand.desc)) {
            if (t.getInternalName().equals("net/minecraft/client/model/geom/ModelPart")) parts.add(slot);
            slot += t.getSize();
        }
        assertEquals(2, parts.size());
        List<Integer> drawn = new ArrayList<>();
        int part = -1;
        for (AbstractInsnNode in : hand.instructions) {
            if (in instanceof VarInsnNode v && v.getOpcode() == Opcodes.ALOAD && parts.contains(v.var)) part = v.var;
            if (in instanceof MethodInsnNode c && c.owner.equals("net/minecraft/client/model/geom/ModelPart") && c.name.equals("render")) drawn.add(part);
        }
        assertEquals(parts, drawn);

        ClassNode mixin = InjectorTargetsKeepThisTest.read(InjectorTargetsKeepThisTest.classBytes("org/kylebeep/legacyconnector/mixin/PlayerRendererLegacySleeveMixin"));
        int hooks = 0;
        for (MethodNode m : mixin.methods) {
            for (AnnotationNode a : InjectorTargetsKeepThisTest.annotations(m)) {
                Object at = InjectorTargetsKeepThisTest.value(a, "at");
                if (at == null) continue;
                AnnotationNode point = (AnnotationNode) (at instanceof List<?> l ? l.get(0) : at);
                assertEquals(1, InjectorTargetsKeepThisTest.value(point, "ordinal"));
                hooks++;
            }
        }
        assertTrue(hooks == 1, hooks + " hooks");
    }
}
