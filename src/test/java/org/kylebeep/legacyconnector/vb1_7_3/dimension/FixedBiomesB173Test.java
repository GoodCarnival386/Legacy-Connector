package org.kylebeep.legacyconnector.vb1_7_3.dimension;

import static org.junit.jupiter.api.Assertions.*;

import legacyconnector.vb1_7_3.net.minecraft.src.DimensionBase;
import legacyconnector.vb1_7_3.net.minecraft.world.biome.Biome;
import legacyconnector.vb1_7_3.net.minecraft.world.biome.source.FixedBiomeSource;
import legacyconnector.vb1_7_3.net.minecraft.world.dimension.Dimension;
import legacyconnector.vb1_7_3.net.minecraft.world.dimension.PortalForcer;
import legacyconnector.vb1_7_3.net.minecraft.world.dimension.SkylandsDimension;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Dimensions with one biome everywhere, among them the game's own sky dimension that mods extend; and one that cannot start. */
class FixedBiomesB173Test {
    public static class Sky extends SkylandsDimension {}

    public static class Broken extends Dimension {
        @Override public void initBiomeSource() { throw new IllegalStateException("a mod's own fault"); }
    }

    @AfterEach
    void forget() {
        DimensionBase.list.removeIf(d -> d.number == 71 || d.number == 72);
        DimensionBase.order.removeIf(n -> n == 71 || n == 72);
        DimensionRegistrationsB173.removeOwner(null);
    }

    @Test
    void oneBiomeAndClimateEverywhere() {
        var source = new FixedBiomeSource(Biome.SKY, 0.5, 0.25);
        assertSame(Biome.SKY, source.getBiome(-8192, 512));
        assertEquals(0.5, source.getTemperature(3, 4));
        Biome[] area = source.getBiomesInArea(null, 0, 0, 16, 16);
        assertEquals(256, area.length);
        for (Biome b : area) assertSame(Biome.SKY, b);
        assertEquals(0.5, source.temperatureMap[255]);
        assertEquals(0.25, source.downfallMap[255]);
        assertSame(area, source.getBiomesInArea(area, 16, 0, 16, 16), "the caller's array is used again");
        assertEquals(0.5, source.create(null, 0, 0, 2, 2)[3]);
    }

    @Test
    void aSkyDimensionRegistersAndABrokenOneIsLeftOut() {
        new DimensionBase(71, Broken.class, PortalForcer.class) {};
        new DimensionBase(72, Sky.class, PortalForcer.class) {};
        DimensionRegistrationsB173.customBiomes();
        assertNull(DimensionRegistrationsB173.levelKey(71));
        assertNotNull(DimensionRegistrationsB173.levelKey(72));
        assertEquals(java.util.List.of("minecraft:the_end"), DimensionRegistrationsB173.biomeIds(72));
    }
}
