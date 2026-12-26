package org.kylebeep.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import net.minecraft.world.level.block.RenderShape;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.TileDrawn1710;

/** A block that only its tile entity draws is there for minimaps and for the bits that fly off it, as it was in 1.7.10. */
class TileDrawnShape1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    private static RenderShape shapeOf(Block block) {
        return LegacyBlockAdapter.create(block).block().defaultBlockState().getRenderShape();
    }

    @Test
    void aBlockDrawnByItsTileEntityIsNoInvisibleBlock() {
        assertEquals(RenderShape.ENTITYBLOCK_ANIMATED, shapeOf(new TileDrawn1710.Track()));
        assertEquals(RenderShape.INVISIBLE, shapeOf(new TileDrawn1710.Marker()));
    }
}
