package org.kylebeep.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A 1.3.2 chair is a full cube until its renderer drew it and left the seat's box in the block; boxes set during a later draw do not show. */
class SettledBounds132Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    private static double height(LegacyBlockAdapter adapter) {
        return adapter.block().defaultBlockState().getShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, CollisionContext.empty()).max(net.minecraft.core.Direction.Axis.Y);
    }

    @Test
    void theBoxTheRendererLeavesIsTheBlocks() {
        var chair = new Block(Material.wood) {};
        var adapter = LegacyBlockAdapter.create(chair);
        assertEquals(1.0, height(adapter), 1e-6);
        chair.setBlockBounds(0.1875F, 0.005F, 0.1875F, 0.8125F, 0.6875F, 0.8125F);
        LegacyBlockCore.settleBounds(chair);
        assertEquals(0.6875, height(adapter), 1e-6);
        chair.setBlockBounds(0.2F, 0, 0.2F, 0.3F, 0.4F, 0.3F); // the next draw is at a leg
        assertEquals(0.6875, height(adapter), 1e-6);
    }
}
