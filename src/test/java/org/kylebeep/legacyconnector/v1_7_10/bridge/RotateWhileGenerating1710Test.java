package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraftforge.common.util.ForgeDirection;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A structure that turns the game's blocks while land generates turns them in the generation region, not in the real level (#770). */
class RotateWhileGenerating1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.entities();
    }

    /** A world on a generation region (no {@code Level}) with {@code state} everywhere. */
    private static World region(BlockState state, List<String> writes) {
        var level = (LevelAccessor) Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(), new Class<?>[] {LevelAccessor.class}, (proxy, method, args) -> {
            if (method.getName().equals("isClientSide")) return false; // every world view asks that once
            throw new AssertionError("asked the level: " + method);
        });
        return new World(level) {
            @Override
            public BlockState mcc$modernState(int x, int y, int z) {
                return state;
            }

            @Override
            public void mcc$restate(int x, int y, int z, BlockState turned) { // writes into the region
                writes.add(x + " " + y + " " + z + " meta " + BlockBridge.legacyMeta(turned));
            }
        };
    }

    @Test
    void stairsTurnInTheRegion() {
        var writes = new ArrayList<String>();
        // metadata 0 climbs east, 2 climbs south: a quarter turn seen from above
        assertTrue(Blocks.oak_stairs.rotateBlock(region(BlockBridge.toModern(Blocks.oak_stairs, 0), writes), 1, 2, 3, ForgeDirection.UP));
        assertEquals(List.of("1 2 3 meta 2"), writes);
    }

    @Test
    void anotherBlockThereStays() {
        var writes = new ArrayList<String>();
        assertFalse(Blocks.oak_stairs.rotateBlock(region(BlockBridge.toModern(Blocks.stone, 0), writes), 1, 2, 3, ForgeDirection.UP));
        assertEquals(List.of(), writes);
    }
}
