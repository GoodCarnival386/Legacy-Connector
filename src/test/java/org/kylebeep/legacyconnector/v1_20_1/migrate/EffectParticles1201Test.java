package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.core.particles.SimpleParticleType;
import net.neoforged.bus.api.BusBuilder;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_18_2.migrate.RegistryNames1182;

/** The effect swirls of 1.20.1, whose speeds are their colour: two simple types of the layer. */
class EffectParticles1201Test {
    @BeforeAll
    static void bootstrap() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void theTypesOfTheLayer() {
        EffectParticles1201.register(BusBuilder.builder().build());
        SimpleParticleType effect = EffectParticles1201.entityEffect(), ambient = EffectParticles1201.ambientEntityEffect();
        assertSame(effect, EffectParticles1201.entityEffect(), "every read answers the same instance");
        assertNotSame(effect, ambient);
        assertNotSame(ambient, EffectParticles1201.ambientEntityEffect1165());
        assertEquals("legacyconnector:ambient_entity_effect_1165", RegistryNames1182.getRegistryName(EffectParticles1201.ambientEntityEffect1165()).toString());
        assertEquals("legacyconnector:entity_effect", RegistryNames1182.getRegistryName(effect).toString());
        assertEquals("legacyconnector:ambient_entity_effect", RegistryNames1182.getRegistryName(ambient).toString());
        assertFalse(effect.getOverrideLimiter() || ambient.getOverrideLimiter());
    }

    /** Each has the sprites of the game's own effect. */
    @Test
    void theSprites() throws Exception {
        for (String name : new String[] {"entity_effect", "ambient_entity_effect", "ambient_entity_effect_1165"}) {
            try (var in = getClass().getResourceAsStream("/assets/legacyconnector/particles/" + name + ".json")) {
                var textures = com.google.gson.JsonParser.parseString(new String(in.readAllBytes(), java.nio.charset.StandardCharsets.UTF_8)).getAsJsonObject().getAsJsonArray("textures");
                assertEquals(8, textures.size(), name);
                for (int i = 0; i < 8; i++) assertEquals("minecraft:effect_" + (7 - i), textures.get(i).getAsString(), name);
            }
        }
    }
}
