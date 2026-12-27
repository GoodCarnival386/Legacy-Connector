package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;

/** A block whose own code looked into land that was not there waits for that land the next time; others wait for what is right beside them. */
class WaitingBlockReachTest {
    @BeforeAll
    static void bootstrap() throws ReflectiveOperationException {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @AfterEach
    void forget() {
        WaitingBlockReach.forget();
    }

    private static int after(Block block, int x, int z, int chunkX, int chunkZ) {
        WaitingBlockReach.placing(null, block, x, z, () -> WaitingBlockReach.missing(null, chunkX, chunkZ));
        return WaitingBlockReach.of(block);
    }

    @Test
    void theDistanceCoversTheChunkThatWasAskedFor() {
        assertEquals(WaitingBlockReach.LEAST, WaitingBlockReach.of(Blocks.SPONGE));
        assertEquals(16, after(Blocks.SPONGE, 8, 8, 1, 0)); // 8 blocks to the next chunk
        assertEquals(16, after(Blocks.BEACON, -1, 0, -2, 0)); // 16 to the one before, across zero
        assertEquals(32, after(Blocks.CHEST, 15, 15, 0, 2));
        assertEquals(WaitingBlockReach.LEAST, after(Blocks.STONE, 14, 8, 1, 0));
        assertEquals(WaitingBlockReach.LEAST, WaitingBlockReach.of(Blocks.STONE));
    }

    @Test
    void itOnlyGrowsAndHasAnEnd() {
        assertEquals(32, after(Blocks.SPONGE, 0, 0, -2, 0));
        assertEquals(32, after(Blocks.SPONGE, 0, 0, -1, 0));
        assertEquals(WaitingBlockReach.MOST, after(Blocks.SPONGE, 0, 0, 40, 0));
    }

    @Test
    void whatIsAskedOutsideOfAPlacementIsNotNoted() {
        WaitingBlockReach.missing(null, 5, 5);
        assertFalse(WaitingBlockReach.active(null));
        assertThrows(IllegalStateException.class, () -> WaitingBlockReach.placing(null, Blocks.SPONGE, 0, 0, () -> {
            assertTrue(WaitingBlockReach.active(null));
            WaitingBlockReach.placing(null, Blocks.CHEST, 0, 0, () -> {});
            assertTrue(WaitingBlockReach.active(null)); // the outer one goes on
            throw new IllegalStateException();
        }));
        assertFalse(WaitingBlockReach.active(null));
        assertEquals(WaitingBlockReach.LEAST, WaitingBlockReach.of(Blocks.SPONGE));
    }

    @Test
    void onlyRequestsInThePlacementLevelAreLearned() throws ReflectiveOperationException {
        ServerLevel primary = BlocksLevel.of(java.util.Map.of());
        ServerLevel elsewhere = BlocksLevel.of(java.util.Map.of());
        WaitingBlockReach.placing(primary, Blocks.SPONGE, 8, 8, () -> {
            assertTrue(WaitingBlockReach.active(primary));
            assertFalse(WaitingBlockReach.active(elsewhere));
            WaitingBlockReach.missing(elsewhere, 2, 0);
            assertEquals(WaitingBlockReach.LEAST, WaitingBlockReach.of(Blocks.SPONGE));
            WaitingBlockReach.missing(primary, 1, 0);
        });
        assertEquals(16, WaitingBlockReach.of(Blocks.SPONGE));
    }
}
