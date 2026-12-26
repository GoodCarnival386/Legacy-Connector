package org.kylebeep.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_6_4.net.minecraft.src.forge.ISpecialResistance;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Answers of a mod's own items and blocks that the modern game asks for through the adapters. */
class ModRules1710Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @Test
    void anItemWithoutRepairIsNotCombined() {
        assertTrue(ItemCallbacks.combinable(new Item().setMaxStackSize(1).setMaxDamage(100)));
        assertFalse(ItemCallbacks.combinable(new Item().setMaxStackSize(1).setMaxDamage(100).setNoRepair()));
        assertFalse(ItemCallbacks.combinable(new Item() {
            @Override
            public boolean isRepairable() {
                throw new IllegalStateException("a mod's failure");
            }
        }));
    }

    private static final class Plain extends Block {
        Plain() {
            super(Material.rock);
            setResistance(10.0F);
        }
    }

    private static final class Special extends Block implements ISpecialResistance {
        Special() {
            super(Material.rock);
        }

        @Override
        public float getSpecialExplosionResistance(World world, int x, int y, int z, double ex, double ey, double ez, Entity exploder) {
            return y < 10 ? 6000.0F : 1.0F;
        }
    }

    @Test
    void aBlockDecidesItsResistanceByThePlace() {
        assertEquals(6.0F, new Plain().getExplosionResistance(null, null, 0, 5, 0, 0, 0, 0));
        assertEquals(6000.0F, new Special().getExplosionResistance(null, null, 0, 5, 0, 0, 0, 0));
        assertEquals(1.0F, new Special().getExplosionResistance(null, null, 0, 50, 0, 0, 0, 0));
    }

    /** Writes its first data when it is crafted, and goes on the enchanting table though it never wears. */
    private static final class Wand extends Item {
        @Override
        public void onCreated(legacyconnector.v1_7_10.net.minecraft.item.ItemStack stack, World world,
                legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer player) {
            stack.setItemDamage(7);
        }

        @Override
        public boolean isItemTool(legacyconnector.v1_7_10.net.minecraft.item.ItemStack stack) {
            return true;
        }
    }

    @Test
    void anItemTakenFromTheGamesOwnResultSlotIsAskedOnce() {
        var stack = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_PICKAXE);
        ItemCallbacks.created(new Wand(), stack, null, null);
        assertEquals(7, stack.getDamageValue());
        ItemCallbacks.created(new Wand(), net.minecraft.world.item.ItemStack.EMPTY, null, null);
    }

    @Test
    void anItemDecidesWhetherItIsATool() {
        var stack = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.STICK);
        assertEquals(true, ItemCallbacks.enchantable(LegacyItemBinding.of(new Wand().setMaxStackSize(1)), stack));
        assertEquals(false, ItemCallbacks.enchantable(LegacyItemBinding.of(new Wand()), stack)); // 64 to a stack
        assertEquals(null, ItemCallbacks.enchantable(LegacyItemBinding.of(new Item().setMaxStackSize(1)), stack));
    }

    /** Replaceable, walked through and part of a pyramid by its height. */
    private static final class Placed extends Block {
        Placed(Material material) {
            super(material);
        }

        @Override
        public boolean isReplaceable(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z) {
            return y > 10;
        }

        @Override
        public boolean getBlocksMovement(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z) {
            return y > 10;
        }

        @Override
        public boolean isBeaconBase(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z, int bx, int by, int bz) {
            if (by == 0) throw new IllegalStateException("a mod's failure");
            return by == y + 1;
        }
    }

    @Test
    void aBlockAnswersForItsPlace() {
        var level = net.minecraft.world.level.EmptyBlockGetter.INSTANCE;
        var low = new net.minecraft.core.BlockPos(0, 5, 0);
        var high = new net.minecraft.core.BlockPos(0, 50, 0);
        Block block = new Placed(Material.rock);
        assertEquals(true, PlacedAnswers1710.replaceable(block, level, high));
        assertEquals(false, PlacedAnswers1710.replaceable(block, level, low));
        assertEquals(net.minecraft.world.level.pathfinder.PathType.OPEN, PlacedAnswers1710.walkable(block, level, high));
        assertEquals(net.minecraft.world.level.pathfinder.PathType.BLOCKED, PlacedAnswers1710.walkable(block, level, low));
        assertEquals(null, PlacedAnswers1710.walkable(new Placed(Material.water), level, low));
        assertEquals(true, PlacedAnswers1710.beaconBase(block, level, low, low.above()));
        assertEquals(false, PlacedAnswers1710.beaconBase(block, level, low, high));
        assertEquals(null, PlacedAnswers1710.beaconBase(block, level, low, low.atY(0)));
    }

    /** A soil that is fertile above 10 (the world only says where it is asked). */
    private static final class Soil extends Block {
        Soil() {
            super(Material.ground);
        }

        @Override
        public boolean isFertile(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z) {
            if (y == 0) throw new IllegalStateException("a mod's failure");
            return y > 10;
        }
    }

    @Test
    void aSoilDecidesWhetherItIsFertile() {
        assertEquals(true, PlacedAnswers1710.fertile(new Soil(), null, new net.minecraft.core.BlockPos(0, 50, 0)));
        assertEquals(false, PlacedAnswers1710.fertile(new Soil(), null, new net.minecraft.core.BlockPos(0, 5, 0)));
        assertEquals(null, PlacedAnswers1710.fertile(new Soil(), null, new net.minecraft.core.BlockPos(0, 0, 0)));
    }
}
