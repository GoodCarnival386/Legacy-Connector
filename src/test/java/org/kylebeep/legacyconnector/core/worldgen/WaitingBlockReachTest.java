package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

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
        WaitingBlockReach.placing(block, x, z, () -> WaitingBlockReach.missing(chunkX, chunkZ));
        return WaitingBlockReach.of(block);
    }

    @Test
    void theDistanceCoversTheChunkThatWasAskedFor() {
        assertEquals(WaitingBlockReach.LEAST, WaitingBlockReach.of(Blocks.SPONGE));
        assertEquals(16, after(Blocks.SPONGE, 8, 8, 1, 0)); // 8 blocks to the next chunk
        assertEquals(16, after(Blocks.BEACON, -1, 0, -2, 0)); // 16 to the one before, across zero
        assertEquals(32, after(Blocks.CHEST, 15, 15, 0, 2));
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
        WaitingBlockReach.missing(5, 5);
        assertFalse(WaitingBlockReach.active());
        assertThrows(IllegalStateException.class, () -> WaitingBlockReach.placing(Blocks.SPONGE, 0, 0, () -> {
            assertTrue(WaitingBlockReach.active());
            WaitingBlockReach.placing(Blocks.CHEST, 0, 0, () -> {});
            assertTrue(WaitingBlockReach.active()); // the outer one goes on
            throw new IllegalStateException();
        }));
        assertFalse(WaitingBlockReach.active());
        assertEquals(WaitingBlockReach.LEAST, WaitingBlockReach.of(Blocks.SPONGE));
    }
}
