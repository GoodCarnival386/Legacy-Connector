package org.kylebeep.legacyconnector.v1_13_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.13.2's ActiveRenderInfo: a viewpoint over the surface of the water in its block is in the block above. */
class Viewpoint1132Test {
    private static final BlockPos AT = new BlockPos(3, 70, 5);

    @Test
    void theSurfaceDecides() throws Exception {
        GameForTests.boot();
        // running water one half high: 4/9 and a ninth more
        var shallow = Fluids.WATER.getFlowing(4, false).createLegacyBlock();
        var level = BlocksLevel.of(Map.of(AT, shallow, AT.above(), Blocks.GLASS.defaultBlockState()));
        double surface = 70 + shallow.getFluidState().getOwnHeight() + 0.11111111F;
        assertEquals(shallow, Viewpoint1132.blockState(level, new Vec3(3.5, surface - 0.01, 5.5)));
        assertEquals(Fluids.FLOWING_WATER, Viewpoint1132.fluidState(level, new Vec3(3.5, surface - 0.01, 5.5)).getType());
        assertEquals(Blocks.GLASS.defaultBlockState(), Viewpoint1132.blockState(level, new Vec3(3.5, surface + 0.01, 5.5)));
        assertTrue(Viewpoint1132.fluidState(level, new Vec3(3.5, surface + 0.01, 5.5)).isEmpty());
        // no fluid, no rule
        assertEquals(Blocks.GLASS.defaultBlockState(), Viewpoint1132.blockState(level, new Vec3(3.5, 71.99, 5.5)));
    }
}
