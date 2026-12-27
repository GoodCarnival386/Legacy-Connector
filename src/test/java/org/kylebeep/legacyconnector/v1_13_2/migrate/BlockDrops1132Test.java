package org.kylebeep.legacyconnector.v1_13_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What a block drops that has no loot table, by its class, as 1.13 decided it (the game's own blocks stand in for a mod's). */
class BlockDrops1132Test {
    @BeforeAll
    static void bootstrap() throws ReflectiveOperationException {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** How often the item dropped; nothing else may. */
    private static int count(BlockState state, Item item, int fortune, int times) {
        return count(state, item, fortune, times, true);
    }

    private static int count(BlockState state, Item item, int fortune, int times, boolean nothingElse) {
        Random random = new Random(11);
        int n = 0;
        for (int i = 0; i < times; i++) {
            NonNullList<ItemStack> drops = NonNullList.create();
            Blocks1132.plainDrops(state.getBlock(), state, drops, null, BlockPos.ZERO, fortune, random);
            for (ItemStack s : drops) {
                if (s.isEmpty()) continue;
                if (s.is(item)) n += s.getCount();
                else assertTrue(!nothingElse, s.toString());
            }
        }
        return n;
    }

    @Test
    void aPlainBlockDropsItself() {
        assertEquals(10, count(Blocks.STONE.defaultBlockState(), Items.STONE, 3, 10));
    }

    @Test
    void theClassesOfTheGameKeepTheirRules() {
        assertEquals(10, count(Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.TOP), Items.OAK_SLAB, 0, 10));
        assertEquals(20, count(Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.DOUBLE), Items.OAK_SLAB, 0, 10));
        assertEquals(10, count(Blocks.OAK_DOOR.defaultBlockState(), Items.OAK_DOOR, 0, 10));
        assertEquals(0, count(Blocks.OAK_DOOR.defaultBlockState().setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER), Items.OAK_DOOR, 0, 10));
        assertEquals(0, count(Blocks.GLASS.defaultBlockState(), Items.GLASS, 0, 10));
    }

    @Test
    void leavesDropASaplingNowAndThen() {
        int plain = count(Blocks.OAK_LEAVES.defaultBlockState(), Items.OAK_SAPLING, 0, 20_000);
        assertTrue(plain > 850 && plain < 1150, "one in 20: " + plain);
        int fortune = count(Blocks.OAK_LEAVES.defaultBlockState(), Items.OAK_SAPLING, 3, 20_000);
        assertTrue(fortune > 1850 && fortune < 2150, "one in 10: " + fortune);
        assertEquals(200, Blocks1132.withFortune(200, 0, 10, 40));
        assertEquals(180, Blocks1132.withFortune(200, 1, 10, 40));
        assertEquals(120, Blocks1132.withFortune(200, 3, 10, 40));
        assertEquals(40, Blocks1132.withFortune(200, 5, 10, 40));
    }

    @Test
    void cropsGiveTheirHarvestAndSeeds() {
        assertEquals(10, count(Blocks.WHEAT.defaultBlockState(), Items.WHEAT_SEEDS, 0, 10));
        var ripe = Blocks.WHEAT.defaultBlockState().setValue(net.minecraft.world.level.block.CropBlock.AGE, 7);
        Random random = new Random(3);
        int wheat = 0, seeds = 0;
        for (int i = 0; i < 7000; i++) {
            NonNullList<ItemStack> drops = NonNullList.create();
            Blocks1132.plainDrops(ripe.getBlock(), ripe, drops, null, BlockPos.ZERO, 0, random);
            for (ItemStack s : drops) if (s.is(Items.WHEAT)) wheat++; else if (s.is(Items.WHEAT_SEEDS)) seeds++;
        }
        assertEquals(7000, wheat);
        assertTrue(seeds > 11_500 && seeds < 12_500, "three tries at 8 in 14: " + seeds);
        int warts = count(Blocks.NETHER_WART.defaultBlockState().setValue(net.minecraft.world.level.block.NetherWartBlock.AGE, 3), Items.NETHER_WART, 0, 1000);
        assertTrue(warts > 2850 && warts < 3150, "2 to 4: " + warts);
        assertEquals(10, count(Blocks.NETHER_WART.defaultBlockState(), Items.NETHER_WART, 0, 10));
    }

    @Test
    void carrotsPotatoesAndBeetrootsGiveTheirOwnHarvest() {
        assertEquals(Items.CARROT, Blocks1132.cropItem(Blocks.CARROTS));
        assertEquals(Items.POTATO, Blocks1132.cropItem(Blocks.POTATOES));
        assertEquals(Items.BEETROOT, Blocks1132.cropItem(Blocks.BEETROOTS));
        assertEquals(Items.WHEAT, Blocks1132.cropItem(Blocks.WHEAT));
        var ripe = Blocks.POTATOES.defaultBlockState().setValue(net.minecraft.world.level.block.CropBlock.AGE, 7);
        int poisonous = count(ripe, Items.POISONOUS_POTATO, 0, 20_000, false);
        assertTrue(poisonous > 300 && poisonous < 500, "one in 50: " + poisonous);
        assertEquals(0, count(Blocks.POTATOES.defaultBlockState(), Items.POISONOUS_POTATO, 0, 1000, false));
    }

    @Test
    void silkTouchTakesWhatTheClassAllows() {
        assertTrue(Blocks1132.silkHarvest(Blocks.STONE));
        assertTrue(Blocks1132.silkHarvest(Blocks.GLASS_PANE));
        assertTrue(!Blocks1132.silkHarvest(Blocks.OAK_SLAB));
        assertTrue(!Blocks1132.silkHarvest(Blocks.WHEAT));
        assertTrue(!Blocks1132.silkHarvest(Blocks.FURNACE));
    }

    /** A block that drops one thing more and lets the game do the rest. */
    public static class Own extends net.minecraft.world.level.block.Block {
        int asked;

        public Own() {
            super(Properties.of());
        }

        public void func_196255_a(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, float chance, int fortune) {
            asked++;
            Blocks1132.superDropWithChance(this, state, level, pos, chance, fortune);
        }
    }

    @Test
    void theModsOwnDropIsAskedOnce() throws ReflectiveOperationException {
        ((net.minecraft.core.MappedRegistry<?>) net.minecraft.core.registries.BuiltInRegistries.BLOCK).unfreeze(); // left open, as the other tests that make blocks do
        Own block = new Own();
        var level = org.kylebeep.legacyconnector.BlocksLevel.of(Map.of()).withWorldData().withServer();
        Blocks1132.dropAsItem(block.defaultBlockState(), level, BlockPos.ZERO, 0);
        assertEquals(1, block.asked);
    }
}
