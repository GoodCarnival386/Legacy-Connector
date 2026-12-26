package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** What the game's own plants say they are to a soil that asks (Forge's BlockBush.getPlantType, the same in 1.7.10 and 1.12.2). */
class PlantTypes1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static String newer(Object block) {
        return ((legacyconnector.v1_12_2.net.minecraftforge.common.IPlantable) block).getPlantType(null, null).name();
    }

    private static String older(Object block) {
        return ((legacyconnector.v1_7_10.net.minecraftforge.common.IPlantable) block).getPlantType(null, 0, 0, 0).name();
    }

    @Test
    void in1122() {
        assertEquals("Water", newer(legacyconnector.v1_12_2.net.minecraft.init.Blocks.WATERLILY));
        assertEquals("Cave", newer(legacyconnector.v1_12_2.net.minecraft.init.Blocks.RED_MUSHROOM));
        assertEquals("Cave", newer(legacyconnector.v1_12_2.net.minecraft.init.Blocks.BROWN_MUSHROOM));
        assertEquals("Desert", newer(legacyconnector.v1_12_2.net.minecraft.init.Blocks.DEADBUSH));
        assertEquals("Nether", newer(legacyconnector.v1_12_2.net.minecraft.init.Blocks.NETHER_WART));
        assertEquals("Crop", newer(legacyconnector.v1_12_2.net.minecraft.init.Blocks.PUMPKIN_STEM));
        assertEquals("Plains", newer(legacyconnector.v1_12_2.net.minecraft.init.Blocks.SAPLING));
    }

    @Test
    void in1710() {
        assertEquals("Water", older(legacyconnector.v1_7_10.net.minecraft.init.Blocks.waterlily));
        assertEquals("Cave", older(legacyconnector.v1_7_10.net.minecraft.init.Blocks.red_mushroom));
        assertEquals("Desert", older(legacyconnector.v1_7_10.net.minecraft.init.Blocks.deadbush));
        assertEquals("Crop", older(legacyconnector.v1_7_10.net.minecraft.init.Blocks.melon_stem));
        assertEquals("Plains", older(legacyconnector.v1_7_10.net.minecraft.init.Blocks.tallgrass));
    }
}
