package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** Atlas entries of the textures 1.12 models name outside the block and item folders. */
class AtlasSources1122Test {
    private static String source(String id) {
        return Sprites1122.source(ResourceLocation.parse(id)).toString();
    }

    @Test
    void aTextureWithItsOldNameIsReadUnderIt() {
        assertEquals("{\"type\":\"single\",\"resource\":\"minecraft:entity/bed/red\"}", source("minecraft:entity/bed/red"));
        assertEquals("{\"type\":\"single\",\"resource\":\"some:entity/shulker/shulker_silver\"}", source("some:entity/shulker/shulker_silver"));
    }

    @Test
    void aRenamedVanillaTextureKeepsTheModelsName() {
        assertEquals("{\"type\":\"single\",\"resource\":\"minecraft:entity/shulker/shulker_light_gray\",\"sprite\":\"minecraft:entity/shulker/shulker_silver\"}",
                source("minecraft:entity/shulker/shulker_silver"));
    }
}
