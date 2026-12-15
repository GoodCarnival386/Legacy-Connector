package org.kylepitcock.legacyconnector.loader.transform;

import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A mod class that extended Forge 1.20.1's {@code StrictNBTIngredient}: the class maps onto 1.21.1's {@code Ingredient} (its {@code of} calls go to the
 * native data-component ingredient), which has no {@code Ingredient(ItemStack)} constructor, so constructing the subclass failed (GTCEu's circuit
 * ingredient, used by its recipe generation on every world creation). Such a class, recognised after the renames by that constructor call, extends
 * {@code LegacyStrictNBTIngredient} instead, whose constructor and behaviour are 1.20.1's; its super calls go there too.
 */
final class StrictIngredientSubclass1201 {
    private StrictIngredientSubclass1201() {}

    static final String INGREDIENT = "net/minecraft/world/item/crafting/Ingredient";
    static final String LEGACY = "legacyconnector/v1_20_1/net/minecraftforge/common/crafting/LegacyStrictNBTIngredient";
    static final String STACK_CTOR = "(Lnet/minecraft/world/item/ItemStack;)V";

    /** Returns the number of classes moved. */
    static int apply(List<ClassNode> nodes) {
        int moved = 0;
        for (ClassNode n : nodes) {
            if (!INGREDIENT.equals(n.superName) || !callsStackConstructor(n)) continue;
            n.superName = LEGACY;
            for (MethodNode m : n.methods) {
                if (m.instructions == null) continue;
                for (AbstractInsnNode in : m.instructions) {
                    if (in instanceof MethodInsnNode mi && mi.getOpcode() == Opcodes.INVOKESPECIAL && mi.owner.equals(INGREDIENT)) mi.owner = LEGACY;
                }
            }
            moved++;
        }
        return moved;
    }

    private static boolean callsStackConstructor(ClassNode n) {
        for (MethodNode m : n.methods) {
            if (!m.name.equals("<init>") || m.instructions == null) continue;
            for (AbstractInsnNode in : m.instructions) {
                if (in instanceof MethodInsnNode mi && mi.getOpcode() == Opcodes.INVOKESPECIAL && mi.owner.equals(INGREDIENT) && mi.name.equals("<init>")
                        && mi.desc.equals(STACK_CTOR)) return true;
            }
        }
        return false;
    }
}
