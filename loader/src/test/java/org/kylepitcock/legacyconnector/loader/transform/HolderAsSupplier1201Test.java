package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** {@link HolderAsSupplier1201}: a vanilla holder that goes straight into a {@code Supplier} slot is wrapped; other uses stay. */
class HolderAsSupplier1201Test implements Opcodes {
    private static final String REF = "Lnet/minecraft/core/Holder$Reference;";
    private static final String SUP = "Ljava/util/function/Supplier;";

    private static FieldInsnNode click() {
        return new FieldInsnNode(GETSTATIC, "net/minecraft/sounds/SoundEvents", "UI_BUTTON_CLICK", REF);
    }

    private static boolean wrappedAfter(MethodNode m, AbstractInsnNode producer) {
        return producer.getNext() instanceof MethodInsnNode c && c.owner.endsWith("/HolderCompat") && c.name.equals("supplier");
    }

    @Test
    void aHolderStoredInASupplierFieldIsWrapped() {
        MethodNode m = new MethodNode(ACC_PUBLIC, "<init>", "()V", null, null);
        FieldInsnNode get = click();
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(get);
        m.instructions.add(new FieldInsnNode(PUTFIELD, "mod/Button", "clickSound", SUP));
        m.instructions.add(new InsnNode(RETURN));
        m.maxStack = 2;
        m.maxLocals = 1;
        assertEquals(1, HolderAsSupplier1201.apply("mod/Button", m));
        assertTrue(wrappedAfter(m, get));
    }

    @Test
    void aHolderPassedAsASupplierArgumentIsWrapped() {
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "sounds", "(Lmod/Builder;)V", null, null);
        FieldInsnNode get = click();
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(get);
        m.instructions.add(new org.objectweb.asm.tree.LdcInsnNode(1f));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, "mod/Builder", "playExisting", "(" + SUP + "F)Lmod/Builder;", false));
        m.instructions.add(new InsnNode(POP));
        m.instructions.add(new InsnNode(RETURN));
        m.maxStack = 3;
        m.maxLocals = 1;
        assertEquals(1, HolderAsSupplier1201.apply("mod/Sounds", m));
        assertTrue(wrappedAfter(m, get));
    }

    @Test
    void aHolderUsedAsAHolderOrCopiedStays() {
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "keep", "(Lmod/Builder;)V", null, null);
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(click());
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, "mod/Builder", "holder", "(Lnet/minecraft/core/Holder;)V", false));
        // a copy (stored, loaded back) that reaches a Supplier slot: its source is the load, not the field read
        m.instructions.add(click());
        m.instructions.add(new VarInsnNode(ASTORE, 1));
        m.instructions.add(new VarInsnNode(ALOAD, 0));
        m.instructions.add(new VarInsnNode(ALOAD, 1));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, "mod/Builder", "sup", "(" + SUP + ")V", false));
        m.instructions.add(new InsnNode(RETURN));
        m.maxStack = 2;
        m.maxLocals = 2;
        assertEquals(0, HolderAsSupplier1201.apply("mod/Keep", m));
    }

    @Test
    void aHolderReturnedAsASupplierIsWrapped() {
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "sound", "()" + SUP, null, null);
        FieldInsnNode get = click();
        m.instructions.add(get);
        m.instructions.add(new InsnNode(ARETURN));
        m.maxStack = 1;
        m.maxLocals = 0;
        assertEquals(1, HolderAsSupplier1201.apply("mod/Sounds", m));
        assertTrue(wrappedAfter(m, get));
    }
}
