package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.core.worldgen.PackedChunkWrites;

/** The mark "direction comes from the walls" of a waiting block write must not be taken for anything else: once it equalled the redstone update's, which places nothing. */
class WaitingWriteMarksTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        // the state ids are filled when the registries are baked, which a unit test never does: air is 0, then the block of the test
        for (var state : List.of(Blocks.AIR.defaultBlockState(), Blocks.FURNACE.defaultBlockState())) {
            if (Block.BLOCK_STATE_REGISTRY.getId(state) < 0) Block.BLOCK_STATE_REGISTRY.add(state);
        }
    }

    @Test
    void unpackedMarkIsNotARedstoneUpdate() {
        assertNotEquals(DeferredGenWrites.REDSTONE_UPDATE, DeferredGenWrites.META_FROM_WALLS);
        assertNotEquals(-1, DeferredGenWrites.META_FROM_WALLS, "-1 is a write without the mark");
    }

    @Test
    void packedMarkKeepsTheBlock() {
        PackedChunkWrites writes = new PackedChunkWrites();
        int id = Block.getId(Blocks.FURNACE.defaultBlockState());
        assertTrue(id > 0, "the furnace needs an id of its own, 0 is air");
        assertTrue(Block.BLOCK_STATE_REGISTRY.size() < DeferredGenWrites.FROM_WALLS);
        writes.put(1, 64, 2, id | DeferredGenWrites.FROM_WALLS, 3, false);
        int value = writes.get(1, 64, 2);
        assertTrue(value >= 0, "a negative value is a metadata change");
        assertSame(Blocks.FURNACE.defaultBlockState(), DeferredGenWrites.stateOf(value));
        assertSame(Blocks.FURNACE.defaultBlockState(), DeferredGenWrites.stateOf(id));
        assertEquals(DeferredGenWrites.FROM_WALLS, value & DeferredGenWrites.FROM_WALLS);
        assertEquals(3, writes.sourceOf(1, 64, 2));
    }
}
