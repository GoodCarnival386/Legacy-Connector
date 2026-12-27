package org.kylebeep.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.vb1_7_3.net.minecraft.block.material.Material;
import legacyconnector.vb1_7_3.net.minecraft.util.math.Box;
import legacyconnector.vb1_7_3.net.minecraft.util.math.MathHelper;
import legacyconnector.vb1_7_3.net.minecraft.util.math.Vec3d;
import legacyconnector.vb1_7_3.net.minecraft.world.biome.Biome;
import org.junit.jupiter.api.Test;

/** Values the official Beta 1.7.3 jar answers (tools/dev/original-check). */
class OriginalValuesB173Test {
    @Test
    void aBoxContractedByMoreThanItsHalfStaysInsideOut() {
        Box box = Box.create(0, 0, 0, 1, 1, 1).contract(0.75, 0, 0);
        assertEquals(0.75, box.minX);
        assertEquals(0.25, box.maxX);
        assertFalse(box.intersects(Box.create(0, 0, 0, 1, 1, 1).contract(0.75, 0, 0)));
        assertEquals("box[0.75, 0.0, 0.0 -> 0.25, 1.0, 1.0]", box.toString());
    }

    @Test
    void aPointOnAFaceIsNotInTheBox() {
        Box box = Box.create(0, 0, 0, 1, 1, 1);
        assertFalse(box.contains(Vec3d.create(0, 0.5, 0.5)));
        assertTrue(box.contains(Vec3d.create(0.5, 0.5, 0.5)));
    }

    @Test
    void lengthsHaveThePrecisionOfAFloat() {
        assertEquals((double) (float) Math.sqrt(3), Vec3d.create(1, 1, 1).length());
        assertEquals((double) (float) Math.sqrt(3), Vec3d.create(0, 0, 0).distanceTo(Vec3d.create(1, 1, 1)));
    }

    @Test
    void helpers() {
        assertEquals(-2, MathHelper.floor(-1.5));
        assertEquals(-1, MathHelper.floorDiv(-1, 16));
        assertEquals(-2, MathHelper.floorDiv(-17, 16));
        assertEquals(3.0, MathHelper.absMax(-3, 2));
        assertTrue(MathHelper.isNullOrEmpty(""));
    }

    @Test
    void materialsAndBiomes() {
        assertTrue(Material.FIRE.isReplaceable());
        assertTrue(Material.WATER.blocksVision());
        assertFalse(Material.PLANT.blocksVision());
        assertEquals(353825, Biome.FOREST.grassColor);
        assertEquals(5169201, Biome.PLAINS.foliageColor);
        assertEquals(12632319, Biome.SKY.getSkyColor(0.5F));
        // in steps of a 63rd: 0.951 counts as 59 of them, which is below 0.95
        assertSame(Biome.SAVANNA, Biome.getBiome(0.951, 0.0));
        assertSame(Biome.DESERT, Biome.getBiome(1.0, 0.0));
    }
}
