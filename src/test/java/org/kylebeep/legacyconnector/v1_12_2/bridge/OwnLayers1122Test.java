package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_12_2.net.minecraft.block.BlockBed;
import legacyconnector.v1_12_2.net.minecraft.block.BlockChorusFlower;
import legacyconnector.v1_12_2.net.minecraft.block.BlockChorusPlant;
import legacyconnector.v1_12_2.net.minecraft.block.BlockDoor;
import legacyconnector.v1_12_2.net.minecraft.block.BlockTripWireHook;
import legacyconnector.v1_12_2.net.minecraft.util.BlockRenderLayer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.Allocated;

/** The layer a mod's door, bed or hook inherits is one that cuts out, not the solid one. */
class OwnLayers1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theyAreCutOut() throws ReflectiveOperationException {
        assertEquals(BlockRenderLayer.CUTOUT, Allocated.of(BlockDoor.class).getRenderLayer());
        assertEquals(BlockRenderLayer.CUTOUT, Allocated.of(BlockBed.class).getRenderLayer());
        assertEquals(BlockRenderLayer.CUTOUT, Allocated.of(BlockChorusFlower.class).getRenderLayer());
        assertEquals(BlockRenderLayer.CUTOUT, Allocated.of(BlockChorusPlant.class).getRenderLayer());
        assertEquals(BlockRenderLayer.CUTOUT_MIPPED, Allocated.of(BlockTripWireHook.class).getRenderLayer());
    }
}
