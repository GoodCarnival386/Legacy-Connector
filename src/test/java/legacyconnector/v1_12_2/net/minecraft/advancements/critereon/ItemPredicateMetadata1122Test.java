package legacyconnector.v1_12_2.net.minecraft.advancements.critereon;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonParser;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** ItemPredicate.test of 1.12.2 compares "data" with ItemStack.getMetadata(), which the item answers. */
class ItemPredicateMetadata1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theItemIsAsked() {
        var item = new Item() {
            @Override
            public int getMetadata(ItemStack stack) {
                return 3;
            }
        };
        var stack = new ItemStack(item);
        assertTrue(ItemPredicate.deserialize(JsonParser.parseString("{\"data\":3}")).test(stack));
        assertFalse(ItemPredicate.deserialize(JsonParser.parseString("{\"data\":0}")).test(stack));
    }
}
