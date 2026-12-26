package legacyconnector.v1_12_2.net.minecraft.item;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.item.crafting.Ingredient;
import legacyconnector.v1_12_2.net.minecraftforge.oredict.OreDictionary;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testmod1122.OwnMetaItems;

/** A recipe or ore entry for an item that keeps its subtype in the tag: the item says which subtype a stack is, not the stored number. */
class OwnMetadataMatching1122Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static final Item ITEM = new OwnMetaItems.InTag();

    private static ItemStack kind(int kind) {
        ItemStack stack = new ItemStack(ITEM);
        stack.getOrCreateSubCompound("other");
        stack.getTagCompound().setInteger("kind", kind);
        return stack;
    }

    @Test
    void anIngredientForTheEmptyOneDoesNotTakeAFilledOne() {
        Ingredient empty = Ingredient.fromStacks(new ItemStack(ITEM));
        assertTrue(empty.apply(new ItemStack(ITEM)));
        assertFalse(empty.apply(kind(1)));
    }

    @Test
    void anOreEntryForTheEmptyOneDoesNotMatchAFilledOne() {
        assertTrue(OreDictionary.itemMatches(new ItemStack(ITEM), new ItemStack(ITEM), false));
        assertFalse(OreDictionary.itemMatches(new ItemStack(ITEM), kind(1), false));
    }
}
