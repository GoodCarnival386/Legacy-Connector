package org.kylebeep.legacyconnector.v1_12_2.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.math.RayTraceResult;
import legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.OwnTrace1122;

/** 1.12.2's {@code World.rayTraceBlocks} went on to the next cell where a block's {@code collisionRayTrace} answered null, and gave back the first answer as it was. */
class OwnTrace1122Test {
    private static OwnTrace1122.OneWay oneWay;
    private static Block wall;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
        oneWay = hosted(new OwnTrace1122.OneWay(), "oneway");
        wall = hosted(new Block(Material.ROCK), "wall");
    }

    private static <B extends Block> B hosted(B legacy, String name) {
        legacy.setRegistryName(new ResourceLocation("owntrace", name));
        legacy.mcc$modern = new Legacy1122PlainBlock(legacy, BlockBehaviour.Properties.of());
        return legacy;
    }

    private static BlockState state(Block block) {
        return ((net.minecraft.world.level.block.Block) block.mcc$modern).defaultBlockState();
    }

    private static RayTraceResult trace(double from, double to, boolean onlyBoxes) throws ReflectiveOperationException {
        var level = BlocksLevel.of(Map.of(new BlockPos(3, 70, 5), state(oneWay), new BlockPos(3, 70, 7), state(wall), new BlockPos(3, 70, 3), state(wall)))
                .withWorldData().withServer();
        return World.mcc$wrap(level).rayTraceBlocks(new Vec3d(3.5, 70.5, from), new Vec3d(3.5, 70.5, to), false, onlyBoxes, false);
    }

    @Test
    void theLineGoesOnWhereTheBlockAnswersNull() throws ReflectiveOperationException {
        for (boolean onlyBoxes : new boolean[] {false, true}) {
            var hit = trace(4.5, 9.5, onlyBoxes);
            assertNotNull(hit);
            assertEquals(7.0, hit.hitVec.z, 1e-6);
        }
    }

    @Test
    void theBlocksOwnHitIsTheResult() throws ReflectiveOperationException {
        for (boolean onlyBoxes : new boolean[] {false, true}) {
            var hit = trace(6.5, 1.5, onlyBoxes);
            assertNotNull(hit);
            assertSame(oneWay.last, hit);
            assertEquals(4, hit.subHit);
            assertEquals(5.5, hit.hitVec.z, 1e-6);
        }
    }
}
