package legacyconnector.v1_12_2.net.minecraft.item.crafting;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import testmod1122.OwnMetaItems;

class WildcardStacks1122Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void aWildcardShowsTheSubtypesAndStaysOneForTheLayer() {
        Ingredient ing = Ingredient.fromStacks(new ItemStack(new OwnMetaItems.TwoKinds(), 1, 32767));
        assertEquals("[0, 1]", Arrays.stream(ing.getMatchingStacks()).map(ItemStack::getMetadata).toList().toString());
        assertEquals(1, ing.mcc$listedStacks().length);
        assertEquals(32767, ing.mcc$listedStacks()[0].mcc$rawDamage());
    }
}
