package org.kylebeep.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Forward stage Y0: a mod's own recipe class of 1.13.2 implements {@code IRecipe} alone, and Forge 25 answers {@code IForgeRecipe.getType()} with the crafting
 * type for one that says nothing. 1.14 gave crafting recipes an interface of their own, and the game casts every recipe of that type to it: such a class
 * implements {@code CraftingRecipe} too. A class that names its type is left alone. Runs before the rows, whose default would answer the type.
 */
final class CraftingRecipe1132Pass {
    static final String RECIPE = "net/minecraft/world/item/crafting/Recipe", CRAFTING = "net/minecraft/world/item/crafting/CraftingRecipe";
    private static final String TYPE = "()Lnet/minecraft/world/item/crafting/RecipeType;";
    private static final String CATEGORY = "()Lnet/minecraft/world/item/crafting/CraftingBookCategory;";

    private CraftingRecipe1132Pass() {}

    static int apply(ClassNode node, Mc1201Hierarchy h) {
        if ((node.access & Opcodes.ACC_INTERFACE) != 0 || !h.isSubclassOf(node.name, RECIPE) || h.isSubclassOf(node.name, CRAFTING)) return 0;
        // the class above it is a recipe already: that one is changed, or is a game class of another type
        if (h.isSubclassOf(node.superName, RECIPE)) return 0;
        if (declares(node, "getType", TYPE) || h.implementedBelow(node.name, RECIPE, "getType" + TYPE)) return 0;
        node.interfaces.add(CRAFTING);
        if (!declares(node, "category", CATEGORY)) {
            MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "category", CATEGORY, null, null);
            m.visitVarInsn(Opcodes.ALOAD, 0);
            m.visitMethodInsn(Opcodes.INVOKESTATIC, "org/kylebeep/legacyconnector/v1_19_2/migrate/AbstractGaps1192", "craftingCategory",
                    "(Ljava/lang/Object;)Lnet/minecraft/world/item/crafting/CraftingBookCategory;", false);
            m.visitInsn(Opcodes.ARETURN);
            m.visitMaxs(1, 1);
            node.methods.add(m);
        }
        return 1;
    }

    private static boolean declares(ClassNode node, String name, String desc) {
        return node.methods.stream().anyMatch(m -> m.name.equals(name) && m.desc.equals(desc));
    }
}
