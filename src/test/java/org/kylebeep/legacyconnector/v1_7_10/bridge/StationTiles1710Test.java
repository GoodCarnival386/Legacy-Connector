package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.block.BlockContainer;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

class StationTiles1710Test {
    public static class Altar extends TileEntity {}

    /** The infusion altar: its item places metadata 0 without a tile, the formed altar is metadata 1. */
    public static class AltarBlock extends BlockContainer {
        public AltarBlock() {
            super(Material.rock);
        }

        @Override
        public TileEntity createNewTileEntity(World world, int meta) {
            return meta == 1 ? new Altar() : null;
        }
    }

    @Test
    void aFormedStationIsFoundThroughItsOnlyItem() {
        GameForTests.boot();
        var block = new AltarBlock();
        assertEquals(1, CraftingStations.tiles(block, 0, true).size());
        assertTrue(CraftingStations.tiles(block, 0, true).get(0) instanceof Altar);
        assertEquals(1, CraftingStations.tiles(block, 1, false).size());
        assertTrue(CraftingStations.tiles(block, 0, false).isEmpty(), "another item may stand for that kind");
    }

    @Test
    void containersAreKnownByNameOrPackage() {
        assertTrue(CraftingStations.containerPath("thaumcraft/common/container/ContainerArcaneWorkbench.class"));
        assertTrue(CraftingStations.containerPath("mod/gui/BenchContainer.class"));
        assertFalse(CraftingStations.containerPath("mod/gui/GuiBench.class"));
        assertFalse(CraftingStations.containerPath("assets/container.png"));
    }
}
