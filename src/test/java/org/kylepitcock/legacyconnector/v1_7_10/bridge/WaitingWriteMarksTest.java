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

    /** Only a write that is new asks the server for a look at its chunk; one put back to wait for a neighbouring chunk asked again and again, and no chunk task ran any more. */
    @Test
    void aBlockWaitingForANeighbourAsksForNoOtherLook() throws Exception {
        var unsafeField = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafeField.setAccessible(true);
        var unsafe = (sun.misc.Unsafe) unsafeField.get(null);
        var server = (net.minecraft.server.MinecraftServer) unsafe.allocateInstance(net.minecraft.server.dedicated.DedicatedServer.class);
        var tasks = new java.util.concurrent.ConcurrentLinkedQueue<Object>();
        set(net.minecraft.util.thread.BlockableEventLoop.class, "pendingRunnables", server, tasks);
        set(net.minecraft.server.MinecraftServer.class, "serverThread", server, Thread.currentThread());
        var level = (net.minecraft.server.level.ServerLevel) unsafe.allocateInstance(net.minecraft.server.level.ServerLevel.class);
        set(net.minecraft.server.level.ServerLevel.class, "server", level, server);
        int furnace = Block.getId(Blocks.FURNACE.defaultBlockState());
        long key = net.minecraft.world.level.ChunkPos.asLong(4, 5);

        DeferredGenWrites.putBack(level, key, 15, 64, 2, furnace, 1);
        assertEquals(0, tasks.size(), "its own chunk is loaded: a look now would put it back again");
        assertEquals(List.of(key), java.util.Arrays.stream(DeferredGenWrites.pendingChunks(level)).boxed().toList(), "it still waits");

        DeferredGenWrites.updateRedstoneWhenLoaded(level, new net.minecraft.core.BlockPos(6 * 16, 64, 0), Blocks.REDSTONE_LAMP.defaultBlockState());
        assertEquals(1, tasks.size(), "a new write is placed at once when its chunk is loaded");
    }

    private static void set(Class<?> owner, String field, Object target, Object value) throws Exception {
        var f = owner.getDeclaredField(field);
        f.setAccessible(true);
        f.set(target, value);
    }
}
