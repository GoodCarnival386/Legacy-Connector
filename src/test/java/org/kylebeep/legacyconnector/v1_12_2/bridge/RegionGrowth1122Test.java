package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.BlockMushroom;
import legacyconnector.v1_12_2.net.minecraft.block.BlockPlanks;
import legacyconnector.v1_12_2.net.minecraft.block.BlockSapling;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemDye;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.GenRegionForTests;

/**
 * What a mod's generator does with the game's own plants in a chunk being generated, where there is no level to ask: they work through the region, as
 * 1.12.2's did in its world (its bytecode was read for each). The region has no features of the modern game, so only the small oak can grow in it.
 */
class RegionGrowth1122Test {
    private static final BlockPos AT = new BlockPos(5, 70, 5);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    /** Shows the same number each time. */
    private static final class Shows extends Random {
        private final int number;
        private final float part;

        Shows(int number, float part) {
            this.number = number;
            this.part = part;
        }

        @Override
        public int nextInt(int sides) {
            return Math.min(number, sides - 1);
        }

        @Override
        public float nextFloat() {
            return part;
        }
    }

    private final World world = world();
    private final BlockSapling sapling = (BlockSapling) (Object) Blocks.SAPLING;

    private static World world() {
        try {
            return WorldBridge1122.wrap(GenRegionForTests.empty());
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    private IBlockState sapling(BlockPlanks.EnumType wood, int stage) {
        return sapling.getDefaultState().withProperty(BlockSapling.TYPE, wood).withProperty(BlockSapling.STAGE, stage);
    }

    private void isSapling(BlockPos pos, BlockPlanks.EnumType wood, int stage) {
        IBlockState there = world.getBlockState(pos);
        assertSame(sapling, there.getBlock());
        assertEquals(wood, there.getValue(BlockSapling.TYPE));
        assertEquals(stage, there.getValue(BlockSapling.STAGE));
    }

    @Test
    void aSaplingReachesItsSecondStageFirst() {
        world.setBlockState(AT, sapling(BlockPlanks.EnumType.BIRCH, 0), 2);
        sapling.grow(world, AT, world.getBlockState(AT), new Shows(5, 0));
        isSapling(AT, BlockPlanks.EnumType.BIRCH, 1);
    }

    /** The soil is the modern game's dirt tag, which no data pack has bound here. */
    @Test
    void anOakGrowsOnGrassAndNotOnStone() throws ReflectiveOperationException {
        var bind = net.minecraft.core.Holder.Reference.class.getDeclaredMethod("bindTags", java.util.Collection.class);
        bind.setAccessible(true);
        var grass = net.minecraft.world.level.block.Blocks.GRASS_BLOCK.builtInRegistryHolder();
        var before = grass.tags().toList();
        bind.invoke(grass, java.util.List.of(net.minecraft.tags.BlockTags.DIRT));
        try {
            growOaks();
        } finally {
            bind.invoke(grass, before);
        }
    }

    private void growOaks() {
        world.setBlockState(AT.down(), Blocks.GRASS.getDefaultState(), 2);
        world.setBlockState(AT, sapling(BlockPlanks.EnumType.OAK, 1), 2);
        sapling.grow(world, AT, world.getBlockState(AT), new Shows(1, 0));
        assertSame(Blocks.LOG, world.getBlockState(AT).getBlock());

        BlockPos other = AT.add(12, 0, 0);
        world.setBlockState(other.down(), Blocks.STONE.getDefaultState(), 2);
        world.setBlockState(other, sapling(BlockPlanks.EnumType.OAK, 1), 2);
        sapling.grow(world, other, world.getBlockState(other), new Shows(1, 0));
        isSapling(other, BlockPlanks.EnumType.OAK, 1);
    }

    @Test
    void fourSpruceSaplingsComeBackTogether() {
        for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) world.setBlockState(AT.add(x, 0, z), sapling(BlockPlanks.EnumType.SPRUCE, 1), 2);
        sapling.generateTree(world, AT.add(1, 0, 1), sapling(BlockPlanks.EnumType.SPRUCE, 1), new Shows(5, 0));
        for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++) isSapling(AT.add(x, 0, z), BlockPlanks.EnumType.SPRUCE, 1);
        assertTrue(world.isAirBlock(AT.add(2, 0, 2)));
    }

    @Test
    void aLoneDarkOakStays() {
        world.setBlockState(AT, sapling(BlockPlanks.EnumType.DARK_OAK, 1), 2);
        sapling.generateTree(world, AT, world.getBlockState(AT), new Shows(5, 0));
        isSapling(AT, BlockPlanks.EnumType.DARK_OAK, 1);
    }

    @Test
    void aMushroomWithoutRoomComesBack() {
        world.setBlockState(AT, Blocks.RED_MUSHROOM.getDefaultState(), 2);
        assertFalse(((BlockMushroom) (Object) Blocks.RED_MUSHROOM).generateBigMushroom(world, AT, world.getBlockState(AT), new Shows(0, 0)));
        assertSame(Blocks.RED_MUSHROOM, world.getBlockState(AT).getBlock());
    }

    /** Makes the world's next random part a small one (bone meal helps) or a large one. */
    private void nextPart(boolean small) {
        long seed = 0;
        while (new Random(seed).nextFloat() < 0.45F != small) seed++;
        world.rand.setSeed(seed);
    }

    @Test
    void boneMealIsUsedUpWhereverSomethingCanGrow() {
        ItemStack meal = new ItemStack(Items.DYE, 3, 15);
        world.setBlockState(AT, sapling(BlockPlanks.EnumType.BIRCH, 0), 2);
        nextPart(false);
        assertTrue(ItemDye.applyBonemeal(meal, world, AT));
        assertEquals(2, meal.getCount(), "it did not help this time and is gone all the same");
        isSapling(AT, BlockPlanks.EnumType.BIRCH, 0);
        nextPart(true);
        assertTrue(ItemDye.applyBonemeal(meal, world, AT));
        assertEquals(1, meal.getCount());
        isSapling(AT, BlockPlanks.EnumType.BIRCH, 1);

        world.setBlockState(AT, Blocks.STONE.getDefaultState(), 2);
        assertFalse(ItemDye.applyBonemeal(meal, world, AT));
        assertEquals(1, meal.getCount());
    }
}
