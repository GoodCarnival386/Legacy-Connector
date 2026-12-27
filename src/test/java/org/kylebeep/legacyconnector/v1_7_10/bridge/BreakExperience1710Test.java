package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraftforge.event.world.BlockEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** Forge 1.7.10's break event starts with the experience the block gives the player who breaks it. */
class BreakExperience1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static final class Miner extends EntityPlayer {
        Miner() {
            super(null, null);
        }

        @Override
        public ItemStack getHeldItem() {
            return null;
        }
    }

    private static final class Log extends Block {
        Log() {
            super(Material.wood);
        }

        @Override
        public int getExpDrop(IBlockAccess world, int metadata, int fortune) {
            return 9;
        }
    }

    @Test
    void theBreakEventKnowsTheExperience() throws Exception {
        var world = World.mcc$wrap(BlocksLevel.of(Map.of()).withServer());
        var event = new BlockEvent.BreakEvent(3, 70, -5, world, new Log(), 0, Allocated.of(Miner.class));
        assertEquals(9, event.getExpToDrop());
        assertFalse(event.mcc$expSet());
        event.setExpToDrop(20);
        assertTrue(event.mcc$expSet());
        assertEquals(20, event.getExpToDrop());
    }

    @Test
    void aBreakWithoutAFollowUpDropsItsPendingExperienceOnStop() throws Exception {
        var level = BlocksLevel.of(Map.of()).withServer();
        var at = new net.minecraft.core.BlockPos(3, 70, -5);
        org.kylebeep.legacyconnector.core.BreakExperience.set(level, at, 20, null);
        org.kylebeep.legacyconnector.core.WorldStateReset.serverStopped();
        assertNull(org.kylebeep.legacyconnector.core.BreakExperience.take(level, at));
    }

    @Test
    void redstoneOreGivesSome() {
        for (int i = 0; i < 50; i++) {
            int exp = legacyconnector.v1_7_10.net.minecraft.init.Blocks.redstone_ore.getExpDrop(null, 0, 0);
            assertTrue(exp >= 1 && exp <= 5, "" + exp);
        }
    }
}
