package org.kylebeep.legacyconnector.v1_7_10.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.BlockPortal;
import legacyconnector.v1_7_10.net.minecraft.block.BlockSapling;
import legacyconnector.v1_7_10.net.minecraft.block.IGrowable;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemDye;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.Broken1710;
import testmod1710.OwnKinds1710;

/**
 * What a mod's generator does with the game's own plants and portals in a chunk being generated, where there is no level to ask: they work through the
 * world handed over, as 1.7.10's did (its bytecode was read for each).
 */
class RegionGrowth1710Test {
    /** A world of air (the yard is stone where nothing was set); stone a test sets stays. */
    private final Broken1710.Yard yard = new Broken1710.Yard() {
        private final java.util.Set<net.minecraft.core.BlockPos> set = new java.util.HashSet<>();

        @Override
        public boolean setBlock(int x, int y, int z, Block block, int metadata, int flags) {
            set.add(new net.minecraft.core.BlockPos(x, y, z));
            return super.setBlock(x, y, z, block, metadata, flags);
        }

        @Override
        public Block getBlock(int x, int y, int z) {
            return set.contains(new net.minecraft.core.BlockPos(x, y, z)) ? super.getBlock(x, y, z) : Blocks.air;
        }
    };
    private final BlockSapling sapling = (BlockSapling) (Object) Blocks.sapling;

    @BeforeAll
    static void boot() {
        GameForTests.entities();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static OwnKinds1710.Dice shows(int number) {
        return new OwnKinds1710.Dice(number);
    }

    @Test
    void aSaplingIsMarkedFirst() {
        yard.setBlock(0, 64, 0, sapling, 2, 2);
        sapling.markOrGrowMarked(yard, 0, 64, 0, shows(5));
        assertSame(sapling, yard.getBlock(0, 64, 0));
        assertEquals(10, yard.getBlockMetadata(0, 64, 0));
    }

    @Test
    void whereNoTreeFitsTheSaplingComesBackUnmarked() {
        yard.setBlock(0, 64, 0, sapling, 8, 2);
        sapling.markOrGrowMarked(yard, 0, 64, 0, shows(5));
        assertSame(sapling, yard.getBlock(0, 64, 0));
        assertEquals(0, yard.getBlockMetadata(0, 64, 0));
    }

    @Test
    void fourSpruceSaplingsAreTakenTogether() {
        for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) yard.setBlock(x, 64, z, sapling, 9, 2);
        sapling.growTree(yard, 1, 64, 1, shows(5));
        for (int x = 0; x < 2; x++) {
            for (int z = 0; z < 2; z++) {
                assertSame(sapling, yard.getBlock(x, 64, z));
                assertEquals(1, yard.getBlockMetadata(x, 64, z));
            }
        }
    }

    @Test
    void aLoneDarkOakStays() {
        yard.setBlock(0, 64, 0, sapling, 13, 2);
        sapling.growTree(yard, 0, 64, 0, shows(5));
        assertEquals(13, yard.getBlockMetadata(0, 64, 0));
    }

    @Test
    void aMushroomGrowsHugeOnDirtOnly() {
        yard.setBlock(0, 63, 0, Blocks.dirt, 0, 2);
        yard.setBlock(0, 64, 0, Blocks.brown_mushroom, 0, 2);
        var mushroom = (legacyconnector.v1_7_10.net.minecraft.block.BlockMushroom) (Object) Blocks.brown_mushroom;
        assertTrue(mushroom.fertilizeMushroom(yard, 0, 64, 0, shows(0)));
        assertSame(Blocks.brown_mushroom_block, yard.getBlock(0, 64, 0));
        assertSame(Blocks.brown_mushroom_block, yard.getBlock(0, 68, 0));

        yard.setBlock(40, 63, 0, Blocks.stone, 0, 2);
        yard.setBlock(40, 64, 0, Blocks.brown_mushroom, 0, 2);
        assertFalse(mushroom.fertilizeMushroom(yard, 40, 64, 0, shows(0)));
        assertSame(Blocks.brown_mushroom, yard.getBlock(40, 64, 0));
    }

    @Test
    void theGamesPlantsGrowWhenAModFertilizesThem() {
        yard.rand = shows(0);
        yard.setBlock(0, 63, 0, Blocks.grass, 0, 2);
        yard.setBlock(0, 64, 0, Blocks.tallgrass, 2, 2);
        ((IGrowable) (Object) Blocks.tallgrass).fertilize(yard, yard.rand, 0, 64, 0);
        assertSame(Blocks.double_plant, yard.getBlock(0, 64, 0));
        assertEquals(3, yard.getBlockMetadata(0, 64, 0));
        // the large fern has nothing more to give
        assertFalse(((IGrowable) (Object) Blocks.double_plant).canFertilize(yard, 0, 64, 0, false));

        yard.setBlock(5, 64, 0, Blocks.cocoa, 1, 2);
        var cocoa = (IGrowable) (Object) Blocks.cocoa;
        cocoa.fertilize(yard, yard.rand, 5, 64, 0);
        assertEquals(5, yard.getBlockMetadata(5, 64, 0));
        cocoa.fertilize(yard, yard.rand, 5, 64, 0);
        assertEquals(9, yard.getBlockMetadata(5, 64, 0));
        assertFalse(cocoa.canFertilize(yard, 5, 64, 0, false));
    }

    @Test
    void boneMealIsUsedUpWhereSomethingCanGrow() {
        yard.rand = shows(0);
        var meal = new ItemStack(Items.dye, 3, 15);
        yard.setBlock(0, 64, 0, Blocks.wheat, 0, 2);
        assertTrue(ItemDye.func_150919_a(meal, yard, 0, 64, 0));
        assertEquals(2, meal.mcc$count());
        assertTrue(yard.getBlockMetadata(0, 64, 0) >= 2);
        yard.setBlock(0, 64, 0, Blocks.stone, 0, 2);
        assertFalse(ItemDye.func_150919_a(meal, yard, 0, 64, 0));
        assertEquals(2, meal.mcc$count());
    }

    private void frame(int x, int width, int height) {
        for (int i = 0; i < width; i++) {
            yard.setBlock(x + i, 63, 0, Blocks.obsidian, 0, 2);
            yard.setBlock(x + i, 64 + height, 0, Blocks.obsidian, 0, 2);
        }
        for (int up = 0; up < height; up++) {
            yard.setBlock(x - 1, 64 + up, 0, Blocks.obsidian, 0, 2);
            yard.setBlock(x + width, 64 + up, 0, Blocks.obsidian, 0, 2);
        }
    }

    @Test
    void aFrameIsFilledFromAnyPlaceInIt() {
        var portal = (BlockPortal) (Object) Blocks.portal;
        frame(0, 3, 4);
        assertTrue(portal.tryToCreatePortal(yard, 1, 66, 0));
        for (int x = 0; x < 3; x++) {
            for (int y = 64; y < 68; y++) {
                assertSame(Blocks.portal, yard.getBlock(x, y, 0), x + " " + y);
                assertEquals(1, yard.getBlockMetadata(x, y, 0));
            }
        }
        assertSame(Blocks.obsidian, yard.getBlock(3, 64, 0));
        assertFalse(portal.tryToCreatePortal(yard, 1, 64, 0), "filled already");
    }

    @Test
    void aFrameTooLowOrOpenIsNone() {
        var portal = (BlockPortal) (Object) Blocks.portal;
        frame(0, 2, 2);
        assertFalse(portal.tryToCreatePortal(yard, 0, 64, 0));
        frame(20, 2, 3);
        yard.setBlock(21, 67, 0, Blocks.air, 0, 2);
        assertFalse(portal.tryToCreatePortal(yard, 20, 64, 0));
        assertSame(Blocks.air, yard.getBlock(20, 64, 0));
    }
}
