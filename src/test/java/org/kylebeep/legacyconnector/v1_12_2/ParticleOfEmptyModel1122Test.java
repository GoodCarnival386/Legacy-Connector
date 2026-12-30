package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

/** A block drawn by code still has the particle texture its blockstate file names. */
class ParticleOfEmptyModel1122Test {
    private static String of(String variant) {
        return Assets1122.particleOf(JsonParser.parseString(variant).getAsJsonObject());
    }

    @Test
    void theNamedTextureThenTheFirstLayer() {
        assertEquals("mod:blocks/lamp", of("{\"textures\": {\"layer0\": \"mod:blocks/other\", \"particle\": \"mod:blocks/lamp\"}}"));
        assertEquals("mod:blocks/other", of("{\"textures\": {\"layer0\": \"mod:blocks/other\"}}"));
        assertEquals("minecraft:block/glowstone", of("{\"textures\": {\"particle\": \"blocks/glowstone\"}}"), "the game's own textures moved, a mod's keep their folder");
        assertNull(of("{\"textures\": {\"particle\": \"#all\"}}"));
        assertNull(of("{\"model\": \"builtin/generated\"}"));
    }
}
