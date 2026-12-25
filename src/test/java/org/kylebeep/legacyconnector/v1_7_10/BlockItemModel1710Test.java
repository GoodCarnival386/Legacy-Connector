package org.kylebeep.legacyconnector.v1_7_10;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import net.neoforged.fml.loading.FMLPaths;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.GameForTests;

/** The item of a block 1.7.10's RenderBlocks drew as one box: its own bounds (#667). */
class BlockItemModel1710Test {
    @BeforeAll
    static void boot(@TempDir Path dir) {
        if (FMLPaths.GAMEDIR.get() == null) FMLPaths.loadAbsolutePaths(dir);
        GameForTests.boot();
    }

    /** A bar on a wall: its bounds follow the metadata in the world, its item is a bar in the middle. */
    private static class Bar extends Block {
        final int type;

        Bar(int type) {
            super(Material.circuits);
            this.type = type;
        }

        @Override
        public int getRenderType() {
            return type;
        }

        @Override
        public void setBlockBoundsForItemRender() {
            setBlockBounds(0.125F, 0.375F, 0.375F, 0.875F, 0.625F, 0.625F);
        }
    }

    private static final class Plain extends Block {
        Plain() {
            super(Material.rock);
        }
    }

    @Test
    void theItemHasTheBoxItsClassSets() {
        Bar bar = new Bar(0);
        assertArrayEquals(new double[] {0.125, 0.375, 0.375, 0.875, 0.625, 0.625}, Assets1710.itemBox(bar, 0), 1e-6);
        // the block's own model is made from its bounds: they stay
        assertEquals(0.0, bar.getBlockBoundsMinX());
        assertEquals(1.0, bar.getBlockBoundsMaxY());
        // a class derived from it counts too
        assertTrue(Assets1710.setsItemBounds(new Bar(0) {}.getClass()));
    }

    @Test
    void otherItemsShowTheBlocksModel() {
        assertNull(Assets1710.itemBox(new Plain(), 0));
        assertNull(Assets1710.itemBox(new Bar(11), 0)); // a fence has a shape, no box
        Bar same = new Bar(0);
        same.setBlockBoundsForItemRender();
        assertNull(Assets1710.itemBox(same, 0));
    }
}
