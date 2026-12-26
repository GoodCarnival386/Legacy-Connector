package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.EnumSkyBlock;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.Chunk;
import legacyconnector.v1_12_2.net.minecraft.world.chunk.EmptyChunk;
import legacyconnector.v1_12_2.net.minecraft.world.storage.DerivedWorldInfo;
import legacyconnector.v1_12_2.net.minecraft.world.storage.WorldInfo;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122BlockCore;
import testmod1122.OwnRedstone1122;

/** Rules of 1.12.2's own comparator, anvil, moving piston, empty chunk and derived world info that a mod's subclass inherits. */
class OwnRedstone1122Test {
    private static final BlockPos AT = new BlockPos(3, 70, 5);

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aComparatorHearsInventoriesThroughABlock() {
        var comparator = new OwnRedstone1122.Comparator();
        assertTrue(comparator.getWeakChanges(null, AT));
        assertTrue(Legacy1122BlockCore.overrides(comparator, "getWeakChanges", IBlockAccess.class, BlockPos.class), "the host asks the block");
        assertTrue(Legacy1122BlockCore.overrides(comparator, "onNeighborChange", IBlockAccess.class, BlockPos.class, BlockPos.class), "the host tells the block");
    }

    @Test
    void anAnvilShowsEverySide() {
        var anvil = new OwnRedstone1122.Anvil();
        assertTrue(anvil.shouldSideBeRendered(anvil.getDefaultState(), null, AT, EnumFacing.UP));
    }

    @Test
    void aMovingPistonIsNoItemAndNoTarget() {
        var moving = new OwnRedstone1122.Moving();
        assertSame(Items.AIR, moving.getItemDropped(moving.getDefaultState(), new Random(0), 0));
        assertNull(moving.collisionRayTrace(moving.getDefaultState(), null, AT, null, null));
    }

    @Test
    void anEmptyChunkHoldsNothing() {
        Chunk chunk = new EmptyChunk(null, 0, 4);
        assertSame(Blocks.AIR, chunk.getBlockState(AT).getBlock());
        assertEquals(255, chunk.getBlockLightOpacity(AT));
        assertEquals(15, chunk.getLightFor(EnumSkyBlock.SKY, AT));
        assertEquals(0, chunk.getLightFor(EnumSkyBlock.BLOCK, AT));
        assertEquals(0, chunk.getHeightValue(3, 5));
        assertFalse(chunk.canSeeSky(AT));
        assertNull(chunk.getTileEntity(AT, Chunk.EnumCreateEntityType.IMMEDIATE));
    }

    /** A mod's own info behind it is asked each time. */
    @Test
    void aDerivedInfoAsksTheOneBehindIt() {
        int[] rain = {10};
        WorldInfo behind = new WorldInfo() {
            @Override
            public int getRainTime() {
                return rain[0];
            }
        };
        var derived = new DerivedWorldInfo(behind);
        rain[0] = 25;
        assertEquals(25, derived.getRainTime());
        derived.setRainTime(99);
        assertEquals(25, derived.getRainTime());
    }
}
