package legacyconnector.v1_7_10.net.minecraft.item;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Up to 1.7.10 lava, water and fire had an item (the set of blocks without one in {@code Item.registerItems} does not name them); a stack of one has an empty modern stack, so it is drawn by its block. */
class BlockWithoutItem1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void lavaIsStillLava() {
        var lava = new ItemStack(Blocks.lava);
        assertSame(Blocks.lava, lava.mcc$blockWithoutItem());
        assertTrue(lava.mcc$displayStack().isEmpty());
        assertSame(Blocks.lava, lava.copy().mcc$blockWithoutItem());
    }

    @Test
    void whatHasAnItemIsThatItem() {
        assertNull(new ItemStack(Blocks.stone).mcc$blockWithoutItem());
        assertNull(new ItemStack((Item) null).mcc$blockWithoutItem());
    }
}
