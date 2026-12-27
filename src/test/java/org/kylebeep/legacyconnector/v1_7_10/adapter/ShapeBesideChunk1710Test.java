package org.kylebeep.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_7_10.net.minecraft.world.WorldServer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.ChunkInTheMaking;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.worldgen.GenerationMonitors;

/**
 * A 1.7.10 block works out its bounds in its own fields, one thread at a time. A pipe at the edge of its chunk asks for the tile entity beside it; when that
 * chunk is still being made, by a worker that asks for the shape of the same kind of pipe, the server thread must not wait for it.
 */
class ShapeBesideChunk1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    @Test
    void aShapeDoesNotWaitForTheChunkNextDoor() throws Exception {
        var chunks = ChunkInTheMaking.of(Biomes.OCEAN);
        chunks.level.legacyconnector$setSlot1710(new WorldServer(chunks.level) {});
        var pipe = new Block(Material.wood) {
            @Override
            public void setBlockBoundsBasedOnState(IBlockAccess world, int x, int y, int z) {
                boolean joined = chunks.level.getServer().isSameThread() && world.getTileEntity(x + 1, y, z) != null;
                setBlockBounds(0, 0, 0, joined ? 1 : 0.75F, 1, 1);
            }
        };
        var state = LegacyBlockAdapter.create(pipe).block().defaultBlockState();
        var at = new BlockPos(15, 64, 5);
        chunks.done(0, 0);
        chunks.work = () -> state.getShape(chunks.level, at, CollisionContext.empty());
        var width = new double[1];
        chunks.onServerThread(() -> {
            width[0] = state.getShape(chunks.level, at, CollisionContext.empty()).max(net.minecraft.core.Direction.Axis.X);
            assertFalse(GenerationMonitors.heldHere(), "afterwards the thread may wait again");
        });
        assertEquals(0.75, width[0], 1e-6);
        assertEquals(0, chunks.waits);
    }
}
