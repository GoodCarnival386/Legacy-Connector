package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.v1_12_2.net.minecraft.block.BlockFence;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The game's fences join a 1.12.2 mod's fence of their own material only. */
class FenceJoinTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void byMaterial() {
        assertTrue(FenceJoin.joins(true, new BlockFence(Material.WOOD)));
        assertFalse(FenceJoin.joins(false, new BlockFence(Material.WOOD)));
        assertTrue(FenceJoin.joins(false, new BlockFence(Material.ROCK)));
        assertFalse(FenceJoin.joins(true, new BlockFence(Material.IRON)));
        assertFalse(FenceJoin.joins(false, new BlockFence(Material.IRON)));
        assertNull(FenceJoin.joins(true, Blocks.OAK_FENCE.defaultBlockState()), "the game's own business");
    }
}
