package org.kylebeep.legacyconnector.v1_7_10;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import net.neoforged.fml.loading.FMLPaths;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.GameForTests;

/** The item of a block 1.7.10's RenderBlocks drew as one box: its own bounds, and the corner a slot shows (#667). */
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

    /** A portal: a tile entity draws it, the block refuses its sides (or both passes); its item was a plain cube all the same. */
    private static final class Undrawn extends Block {
        final boolean sides;

        Undrawn(boolean sides) {
            super(Material.portal);
            this.sides = sides;
        }

        @Override
        public boolean shouldSideBeRendered(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z, int side) {
            return sides;
        }

        @Override
        public boolean canRenderInPass(int pass) {
            return !sides && pass == 0;
        }
    }

    @Test
    void theItemOfABlockNobodyDrawsIsACube() {
        String[] faces = {"testmod:a", "testmod:a", "testmod:a", "testmod:a", "testmod:a", "testmod:a"};
        String cube = Assets1710.model(new Plain(), faces, true).toString();
        for (boolean sides : new boolean[] {false, true}) {
            Undrawn block = new Undrawn(sides);
            assertEquals("{\"textures\":{\"particle\":\"testmod:a\"}}", Assets1710.model(block, faces, false).toString(), "nothing in the world");
            assertEquals(cube, Assets1710.model(block, faces, true).toString());
            assertTrue(Assets1710.itemShape(block, 0).toString().length() > 60, "its item has a model of its own");
        }
        assertNull(Assets1710.itemShape(new Plain(), 0), "a drawn block's item shows the block's model");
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

    /** RenderItem: west on the left, south (where a machine's icon for damage 0 has its front) on the right, both turned to the viewer. */
    @Test
    void aSlotShowsTheSouthFaceOnTheRight() {
        var r = Assets1710.slotDisplay().getAsJsonObject("gui").getAsJsonArray("rotation");
        // as ItemTransform turns the model
        Quaternionf q = new Quaternionf().rotationXYZ((float) Math.toRadians(r.get(0).getAsFloat()), (float) Math.toRadians(r.get(1).getAsFloat()),
                (float) Math.toRadians(r.get(2).getAsFloat()));
        Vector3f south = q.transform(new Vector3f(0, 0, 1)), west = q.transform(new Vector3f(-1, 0, 0)), up = q.transform(new Vector3f(0, 1, 0));
        // 1.7.10's: y down the screen, scale(1, 1, -1), then the turns of RenderItem and renderBlockAsItem
        Quaternionf old = new Quaternionf().rotateX((float) Math.toRadians(210)).rotateY((float) Math.toRadians(45 - 90 + 90));
        for (Vector3f[] pair : new Vector3f[][] {{south, new Vector3f(0, 0, 1)}, {west, new Vector3f(-1, 0, 0)}, {up, new Vector3f(0, 1, 0)}}) {
            Vector3f was = old.transform(pair[1]);
            assertEquals(was.x, pair[0].x, 1e-5);
            assertEquals(-was.y, pair[0].y, 1e-5);
            assertEquals(-was.z, pair[0].z, 1e-5);
        }
        assertTrue(south.x > 0 && south.z > 0, "south: " + south);
        assertTrue(west.x < 0 && west.z > 0, "west: " + west);
    }

    /** A portal: its faces depend on the portal blocks around it, so a lone one shows none. */
    private static final class Portal extends Block {
        Portal() {
            super(Material.portal);
        }

        @Override
        public boolean shouldSideBeRendered(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z, int side) {
            return world.getBlock(x, y, z) == this;
        }
    }

    @Test
    void theItemOfABlockWithoutLoneSidesIsStillDrawn() {
        var shape = Assets1710.itemShape(new Portal(), 0);
        org.junit.jupiter.api.Assertions.assertNotNull(shape, "renderBlockAsItem drew all six faces without asking the block about its sides");
        assertEquals("minecraft:block/cube", shape.get("parent").getAsString());
        assertNull(Assets1710.itemShape(new Plain(), 0), "a plain block's item is its block model");
    }
}
