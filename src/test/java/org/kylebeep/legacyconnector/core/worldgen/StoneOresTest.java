package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

class StoneOresTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void everyOreOfTheGameInDeepslateIsReadAsTheOreInStone() {
        List<Block> deep = List.of(Blocks.DEEPSLATE_COAL_ORE, Blocks.DEEPSLATE_IRON_ORE, Blocks.DEEPSLATE_COPPER_ORE, Blocks.DEEPSLATE_GOLD_ORE, Blocks.DEEPSLATE_REDSTONE_ORE,
                Blocks.DEEPSLATE_EMERALD_ORE, Blocks.DEEPSLATE_LAPIS_ORE, Blocks.DEEPSLATE_DIAMOND_ORE);
        List<Block> stone = List.of(Blocks.COAL_ORE, Blocks.IRON_ORE, Blocks.COPPER_ORE, Blocks.GOLD_ORE, Blocks.REDSTONE_ORE, Blocks.EMERALD_ORE, Blocks.LAPIS_ORE, Blocks.DIAMOND_ORE);
        for (int i = 0; i < deep.size(); i++) assertEquals(stone.get(i).defaultBlockState(), StoneOres.of(deep.get(i).defaultBlockState()));
    }

    /** The write that follows the read: the deep pass kept only what replaces plain stone, so the mod's form of a deepslate ore was refused. */
    @Test
    void anOreInThePlaceOfAnotherIsAnOreWrite() throws ReflectiveOperationException {
        var bind = net.minecraft.core.Holder.Reference.class.getDeclaredMethod("bindTags", java.util.Collection.class);
        bind.setAccessible(true);
        for (Block b : List.of(Blocks.DEEPSLATE_IRON_ORE, Blocks.GOLD_ORE)) bind.invoke(b.builtInRegistryHolder(), List.of(net.neoforged.neoforge.common.Tags.Blocks.ORES));
        var iron = Blocks.DEEPSLATE_IRON_ORE.defaultBlockState();
        org.junit.jupiter.api.Assertions.assertTrue(OreSpread.swapsOre(iron, Blocks.GOLD_ORE.defaultBlockState()));
        for (Block b : List.of(Blocks.STONE_BRICKS, Blocks.AIR, Blocks.CHEST)) org.junit.jupiter.api.Assertions.assertFalse(OreSpread.swapsOre(iron, b.defaultBlockState()));
        org.junit.jupiter.api.Assertions.assertFalse(OreSpread.swapsOre(Blocks.STONE.defaultBlockState(), Blocks.GOLD_ORE.defaultBlockState()));
    }

    @Test
    void anythingElseStays() {
        for (Block b : List.of(Blocks.DEEPSLATE, Blocks.DEEPSLATE_BRICKS, Blocks.IRON_ORE, Blocks.NETHER_GOLD_ORE, Blocks.STONE, Blocks.AIR)) {
            assertSame(b.defaultBlockState(), StoneOres.of(b.defaultBlockState()));
        }
    }
}
