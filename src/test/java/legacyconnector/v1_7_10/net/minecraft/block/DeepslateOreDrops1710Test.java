package legacyconnector.v1_7_10.net.minecraft.block;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** #328: a machine that keeps the ore block it mined hands back a deepslate ore, not the stone one. */
class DeepslateOreDrops1710Test {
    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    @Test
    void aDeepslateOreIsTheOreLegacyCodeAsksAbout() {
        var iron = legacyconnector.v1_7_10.net.minecraft.init.Blocks.iron_ore;
        assertTrue(iron.mcc$showsAs(Blocks.IRON_ORE.defaultBlockState(), 0));
        assertTrue(iron.mcc$showsAs(Blocks.DEEPSLATE_IRON_ORE.defaultBlockState(), 0));
        assertFalse(iron.mcc$showsAs(Blocks.DEEPSLATE_GOLD_ORE.defaultBlockState(), 0));
        assertFalse(iron.mcc$showsAs(Blocks.AIR.defaultBlockState(), 0));
    }

    /** What a machine keeps of the drop is the deepslate ore, and legacy code reads it as the iron ore it knows. */
    @Test
    void theOreBlockKeepsItsRock() {
        var shown = org.kylebeep.legacyconnector.core.OldOreDrops.asBefore(Blocks.DEEPSLATE_IRON_ORE.defaultBlockState(), new net.minecraft.world.item.ItemStack(Items.RAW_IRON));
        var legacy = legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$wrap(shown);
        assertSame(legacyconnector.v1_7_10.net.minecraft.item.Item.getItemFromBlock(legacyconnector.v1_7_10.net.minecraft.init.Blocks.iron_ore), legacy.getItem());
        assertSame(Items.DEEPSLATE_IRON_ORE, legacy.mcc$stack.getItem());
    }
}
