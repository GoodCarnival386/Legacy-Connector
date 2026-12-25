package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** A mod that asks a stack for its size limit is answered by the helper that knows an empty one was 64 high, whatever version the mod was built for. */
class StackSizeRow1201Test implements Opcodes {
    private static final String STACK = "net/minecraft/world/item/ItemStack";

    private static MethodInsnNode asked(String source, String name, String desc) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/MachineSlot";
        n.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC, "limit", "(L" + STACK + ";)" + desc.substring(2), null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 1));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, STACK, name, desc, false));
        m.instructions.add(new InsnNode(IRETURN));
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h, Mc1201Tables.forSource(source));
        return (MethodInsnNode) m.instructions.getLast().getPrevious();
    }

    @Test
    void theLimitOfAStackIsAskedThroughTheHelper() {
        for (String source : new String[] {"1.20.1", "1.19.2", "1.18.2", "1.16.5"}) {
            MethodInsnNode size = asked(source, "getMaxStackSize", "()I");
            assertEquals("org/kylebeep/legacyconnector/v1_20_1/migrate/MiddleCompat.stackMaxStackSize(L" + STACK + ";)I", size.owner + "." + size.name + size.desc, source);
            MethodInsnNode stackable = asked(source, "isStackable", "()Z");
            assertEquals("org/kylebeep/legacyconnector/v1_20_1/migrate/MiddleCompat.stackIsStackable(L" + STACK + ";)Z", stackable.owner + "." + stackable.name + stackable.desc, source);
        }
    }
}
