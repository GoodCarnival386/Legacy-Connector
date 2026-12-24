package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
        assertEquals("minecraft:ambient_entity_effect", RegistryNames1182.getRegistryName(EffectParticles1201.ambientEntityEffect1165()).toString());
        assertEquals("minecraft:entity_effect", RegistryNames1182.getRegistryName(effect).toString());
        assertEquals("minecraft:ambient_entity_effect", RegistryNames1182.getRegistryName(ambient).toString());
        assertFalse(effect.getOverrideLimiter() || ambient.getOverrideLimiter());
    }

    /** A mod that constructs before the registry event asks Forge's registry for the names (Forge 47: {@code getKey}, never null for a particle of the game). */
    @Test
    void theirOldNamesInForgesRegistry() {
        EffectParticles1201.register(BusBuilder.builder().build());
        var registry = legacyconnector.v1_20_1.net.minecraftforge.registries.ForgeRegistries.PARTICLE_TYPES;
        var effect = EffectParticles1201.entityEffect();
        var ambient = EffectParticles1201.ambientEntityEffect();
        var entityName = net.minecraft.resources.ResourceLocation.withDefaultNamespace("entity_effect");
        var ambientName = net.minecraft.resources.ResourceLocation.withDefaultNamespace("ambient_entity_effect");
        assertEquals(entityName, registry.getKey(effect));
        assertEquals(ambientName, registry.getKey(ambient));
        assertEquals(ambientName, registry.getKey(EffectParticles1201.ambientEntityEffect1165()));
        assertEquals(entityName, registry.getResourceKey(effect).orElseThrow().location());
        assertSame(effect, registry.getValue(entityName));
        assertSame(ambient, registry.getValue(ambientName));
        assertTrue(registry.containsKey(entityName) && registry.containsKey(ambientName) && registry.containsValue(effect));
        var witch = net.minecraft.core.particles.ParticleTypes.WITCH;
        assertEquals("minecraft:witch", registry.getKey(witch).toString());
        assertSame(witch, registry.getValue(registry.getKey(witch)));
    }

    /** The same for the barrier of mods up to 1.17.1, which keeps the name the layer gave it. */
    @Test
    void theBarriersNameInForgesRegistry() {
        EffectParticles1201.register(BusBuilder.builder().build());
        org.kylebeep.legacyconnector.v1_17_1.world.BarrierParticle1171.register(BusBuilder.builder().build());
        var barrier = org.kylebeep.legacyconnector.v1_17_1.world.BarrierParticle1171.barrier();
        var registry = legacyconnector.v1_20_1.net.minecraftforge.registries.ForgeRegistries.PARTICLE_TYPES;
        assertEquals("legacyconnector:barrier", registry.getKey(barrier).toString());
        assertEquals("minecraft:smoke", registry.getKey(net.minecraft.core.particles.ParticleTypes.SMOKE).toString());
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
