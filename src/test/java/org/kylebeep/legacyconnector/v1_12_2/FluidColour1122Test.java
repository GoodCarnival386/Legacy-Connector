package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.awt.Color;
import java.nio.file.Path;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.Fluid;
import net.neoforged.fml.loading.FMLPaths;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.GameForTests;

/** The colour a fluid is made with is the colour it answers. */
class FluidColour1122Test {
    @BeforeAll
    static void boot(@TempDir Path dir) {
        if (FMLPaths.GAMEDIR.get() == null) FMLPaths.loadAbsolutePaths(dir);
        GameForTests.boot();
    }

    private static final ResourceLocation STILL = new ResourceLocation("lctest", "still");
    private static final ResourceLocation FLOWING = new ResourceLocation("lctest", "flowing");
    private static final ResourceLocation OVERLAY = new ResourceLocation("lctest", "overlay");

    @Test
    void withoutOneItIsOpaqueWhite() {
        assertEquals(0xFFFFFFFF, new Fluid("plain", STILL, FLOWING).getColor());
        assertEquals(0xFFFFFFFF, new Fluid("covered", STILL, FLOWING, OVERLAY).getColor());
    }

    @Test
    void aNumberIsKeptAsItIs() {
        assertEquals(0x80123456, new Fluid("number", STILL, FLOWING, 0x80123456).getColor());
        assertEquals(0x00ABCDEF, new Fluid("covered_number", STILL, FLOWING, OVERLAY, 0x00ABCDEF).getColor());
    }

    @Test
    void anAwtColourIsKeptWithItsAlpha() {
        assertEquals(0xFF0A141E, new Fluid("colour", STILL, FLOWING, new Color(10, 20, 30)).getColor());
        assertEquals(0x280A141E, new Fluid("covered_colour", STILL, FLOWING, OVERLAY, new Color(10, 20, 30, 40)).getColor());
    }
}
