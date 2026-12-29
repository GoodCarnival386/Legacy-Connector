package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

class CraftingRecipe1132PassTest {
    private static ClassNode cls(String name, String superName, String... interfaces) {
        ClassNode c = new ClassNode();
        c.version = Opcodes.V1_8;
        c.access = Opcodes.ACC_PUBLIC;
        c.name = name;
        c.superName = superName;
        c.interfaces = new ArrayList<>(List.of(interfaces));
        return c;
    }

    private static int[] run(ClassNode... classes) {
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        for (ClassNode c : classes) h.add(c);
        int[] changed = new int[classes.length];
        for (int i = 0; i < changed.length; i++) changed[i] = CraftingRecipe1132Pass.apply(classes[i], h);
        return changed;
    }

    @Test
    void aRecipeWithoutATypeIsACraftingRecipe() {
        ClassNode swap = cls("test/Swap", "java/lang/Object", CraftingRecipe1132Pass.RECIPE), child = cls("test/Child", "test/Swap");
        assertEquals(List.of(1, 0), java.util.Arrays.stream(run(swap, child)).boxed().toList(), "the child has it from its parent");
        assertEquals(List.of(CraftingRecipe1132Pass.RECIPE, CraftingRecipe1132Pass.CRAFTING), swap.interfaces);
        assertEquals(1, swap.methods.stream().filter(m -> m.name.equals("category")).count());
    }

    @Test
    void aRecipeOfAnotherTypeAndTheGamesOwnAreLeftAlone() {
        ClassNode press = cls("test/Press", "java/lang/Object", CraftingRecipe1132Pass.RECIPE);
        press.methods.add(new MethodNode(Opcodes.ACC_PUBLIC, "getType", "()Lnet/minecraft/world/item/crafting/RecipeType;", null, null));
        ClassNode shaped = cls("test/Shaped", "net/minecraft/world/item/crafting/ShapedRecipe");
        ClassNode smelting = cls("test/Smelting", "net/minecraft/world/item/crafting/SmeltingRecipe");
        ClassNode other = cls("test/Other", "java/lang/Object");
        assertEquals(List.of(0, 0, 0, 0), java.util.Arrays.stream(run(press, shaped, smelting, other)).boxed().toList());
    }
}
