package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.FixedBiomeSource;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.dimension.LegacyBiomeSource;

/** The stronghold search waits for the level where an old world answers the biomes: before that every column is the stand-in. */
class LevelBoundGeneratorTest {
    @Test
    void anOldWorldsBiomesNeedTheirLevel() throws Exception {
        GameForTests.boot();
        var lookup = VanillaRegistries.createLookup().lookupOrThrow(Registries.BIOME);
        var old = new LegacyBiomeSource(0, HolderSet.direct(lookup.listElements().toList()));
        assertTrue(LevelBoundGenerator.needsLevel(old));
        for (int i = 0; i < 40; i++) assertTrue(old.getNoiseBiome(i * 512, 0, i * -512, null).is(Biomes.PLAINS), "no level, no biomes of its own");
        var game = VanillaRegistries.createLookup();
        var presets = game.lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST);
        var layered = new org.kylebeep.legacyconnector.v1_7_10.bridge.LegacyLayeredBiomeSource(
                presets.getOrThrow(net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists.OVERWORLD), "a world type", game.lookupOrThrow(Registries.BIOME));
        assertTrue(LevelBoundGenerator.needsLevel(layered), "a world type's own layers are built from its world");
        assertFalse(LevelBoundGenerator.needsLevel(new FixedBiomeSource(lookup.getOrThrow(Biomes.DESERT))));
    }

    /** The game calls it once in the constructor; the mixin there must keep finding it. */
    @Test
    void theConstructorStartsTheSearch() throws Exception {
        int calls = 0;
        try (var in = net.minecraft.server.level.ServerLevel.class.getResourceAsStream("ServerLevel.class")) {
            var node = new org.objectweb.asm.tree.ClassNode();
            new org.objectweb.asm.ClassReader(in).accept(node, 0);
            for (var m : node.methods) {
                if (!m.name.equals("<init>")) continue;
                for (var i : m.instructions) if (i instanceof org.objectweb.asm.tree.MethodInsnNode c && c.name.equals("ensureStructuresGenerated")) calls++;
            }
        }
        assertEquals(1, calls);
    }
}
