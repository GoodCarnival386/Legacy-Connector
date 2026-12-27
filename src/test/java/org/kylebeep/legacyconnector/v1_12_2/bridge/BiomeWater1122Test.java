package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.12.2 multiplied a blue water texture with the biome's colour, as 1.7.10 did; the game now tints a grey one. */
class BiomeWater1122Test {
    private static int water(int multiplier) {
        var json = LegacyBiomes1122.biomeJson(new Biome(new Biome.BiomeProperties("Water").setWaterColor(multiplier)) {});
        return json.getAsJsonObject("effects").get("water_color").getAsInt();
    }

    @Test
    void theColourMultipliesTheDefaultBlue() {
        GameForTests.entities();
        assertEquals(0x3F76E4, water(0xFFFFFF));
        assertEquals(0x087675, water(0x24FF83), "a green multiplier makes teal water, not green");
    }
}
