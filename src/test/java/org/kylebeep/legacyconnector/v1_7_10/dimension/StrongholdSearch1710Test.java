package org.kylebeep.legacyconnector.v1_7_10.dimension;

import static org.junit.jupiter.api.Assertions.assertNull;

import legacyconnector.v1_7_10.net.minecraft.world.WorldType;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;
import legacyconnector.v1_7_10.net.minecraft.world.biome.WorldChunkManager;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The game's stronghold search uses the same legacy biome columns as chunk generation. */
class StrongholdSearch1710Test {
    @Test
    void anAreaOnlyBiomeAtTheEdgeCannotBecomeAStrongholdCandidate() throws Exception {
        GameForTests.boot();
        var lookup = VanillaRegistries.createLookup().lookupOrThrow(Registries.BIOME);
        var source = new LegacyBiomeSource(0, HolderSet.direct(lookup.listElements().toList()));
        var field = LegacyBiomeSource.class.getDeclaredField("manager");
        field.setAccessible(true);
        field.set(source, new WorldChunkManager(1L, WorldType.DEFAULT) {
            @Override
            public BiomeGenBase getBiomeGenAt(int x, int z) {
                return BiomeGenBase.plains;
            }

            @Override
            public BiomeGenBase[] getBiomeGenAt(BiomeGenBase[] out, int x, int z, int w, int h, boolean cache) {
                if (out == null) out = new BiomeGenBase[w * h];
                java.util.Arrays.fill(out, BiomeGenBase.plains);
                out[0] = BiomeGenBase.desert;
                return out;
            }
        });
        assertNull(source.findBiomeHorizontal(0, 0, 0, 112,
                h -> h.is(Biomes.DESERT), RandomSource.create(1L), null));
    }

}
