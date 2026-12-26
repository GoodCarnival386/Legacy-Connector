package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * The 1.16.5 constructor of a moving piston takes the moved state: 1.21.1 puts a position and the block's own state in front, and the mod's state must
 * stay the third argument. Read as another added one it was replaced, and the class did not verify.
 */
class BlockEntityStateParameter1165Test {
    private static final String PISTON = "net/minecraft/world/level/block/piston/PistonMovingBlockEntity";
    private static final String STATE = "net/minecraft/world/level/block/state/BlockState";
    private static final String DIRECTION = "net/minecraft/core/Direction";

    @Test
    void theStateOfTheModStaysWhereItWas() {
        ClassNode c = new ClassNode();
        c.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "test/Pistons", null, "java/lang/Object", null);
        String old = "(L" + STATE + ";L" + DIRECTION + ";ZZ)V";
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "make", old, null, null);
        m.instructions.add(new TypeInsnNode(Opcodes.NEW, PISTON));
        m.instructions.add(new InsnNode(Opcodes.DUP));
        for (int i = 0; i < 4; i++) m.instructions.add(new VarInsnNode(i < 2 ? Opcodes.ALOAD : Opcodes.ILOAD, i));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESPECIAL, PISTON, "<init>", old, false));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxLocals = 4;
        m.maxStack = 6;
        c.methods.add(m);

        assertEquals(1, BlockEntity1165Pass.apply(c, new Mc1201Hierarchy().add(c)));

        List<String> steps = new ArrayList<>();
        MethodInsnNode init = null;
        for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
            if (in instanceof MethodInsnNode call) {
                if (call.name.equals("<init>")) init = call;
                else steps.add(call.name);
            } else if (in instanceof VarInsnNode v && (v.getOpcode() == Opcodes.ALOAD || v.getOpcode() == Opcodes.ILOAD) && !steps.isEmpty()) {
                steps.add(String.valueOf(v.var));
            }
        }
        assertEquals("(Lnet/minecraft/core/BlockPos;L" + STATE + ";L" + STATE + ";L" + DIRECTION + ";ZZ)V", init.desc);
        // the old arguments were stored in 4 to 7
        assertEquals(List.of("pos", "state", "4", "5", "6", "7"), steps);
    }
}
