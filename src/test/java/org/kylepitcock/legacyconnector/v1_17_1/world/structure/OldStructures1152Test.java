package org.kylepitcock.legacyconnector.v1_17_1.world.structure;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Random;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_15_2.migrate.FeatureChunkPlacement1152;
import org.kylepitcock.legacyconnector.v1_15_2.migrate.LegacyStructureEntry1152;
import org.kylepitcock.legacyconnector.v1_15_2.migrate.ScatteredFeature1152;
import org.kylepitcock.legacyconnector.v1_18_2.migrate.Random1182;

/** Structures of 1.14 and 1.15 mods: they are asked for every chunk, locate by their own cells, and their starts keep what they did around the pieces. */
class OldStructures1152Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        if (net.neoforged.fml.loading.LoadingModList.get() == null) {
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        }
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    /** 1.14's start: the constructor with the biome, and its own work after the pieces. */
    static final class Start extends StructureStart1171<NoneFeatureConfiguration> {
        int asked;

        Start(StructureFeature1171<NoneFeatureConfiguration> feature, int x, int z, Biome biome, BoundingBox box, int references, long seed) {
            super(feature, x, z, biome, box, references, seed);
        }

        @Override
        public void postProcess(LevelAccessor level, Random random, BoundingBox box, ChunkPos chunk) {
            super.postProcess(level, random, box, chunk);
            asked++;
        }
    }

    private abstract static class Old extends StructureFeature1171<NoneFeatureConfiguration> {
        Old() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        public StructureStartFactory1171<NoneFeatureConfiguration> getStartFactory() {
            return new StructureStartFactory1171<>() {
                @Override
                public StructureStart1171<NoneFeatureConfiguration> create(StructureFeature1171<NoneFeatureConfiguration> f, int x, int z, Biome biome,
                        BoundingBox box, int references, long seed) {
                    return new Start(f, x, z, biome, box, references, seed);
                }
            };
        }
    }

    static final class Of114 extends Old {
        @Override
        public boolean isFeatureChunk(ChunkGenerator generator, Random random, int x, int z) {
            return x == 3 && z == -4;
        }
    }

    static final class Of115 extends Old {
        @Override
        public boolean isFeatureChunk(BiomeManager biomes, ChunkGenerator generator, Random random, int x, int z, Biome biome) {
            return x == 5;
        }
    }

    static final class Of116 extends Old {
    }

    static final class Scattered extends ScatteredFeature1152<NoneFeatureConfiguration> {
        Scattered() {
            super(NoneFeatureConfiguration.CODEC);
        }

        @Override
        protected int getSpacing(ChunkGenerator generator) {
            return 20;
        }

        @Override
        protected int getRandomSalt() {
            return 4711;
        }

        @Override
        public StructureStartFactory1171<NoneFeatureConfiguration> getStartFactory() {
            return null;
        }
    }

    @Test
    void bothOldChecksAreReachedAndRecognised() {
        assertTrue(new Of114().asksEveryChunk1152());
        assertTrue(new Of115().asksEveryChunk1152());
        assertTrue(new Scattered().asksEveryChunk1152());
        assertFalse(new Of116().asksEveryChunk1152());
        Random random = new Random(1);
        assertTrue(new Of114().isFeatureChunk((BiomeManager) null, null, random, 3, -4, null));
        assertFalse(new Of114().isFeatureChunk((BiomeManager) null, null, random, 3, 4, null));
        WorldgenRandom worldgen = new WorldgenRandom(new LegacyRandomSource(0L));
        assertTrue(new Of116().isFeatureChunk(null, null, 0L, worldgen, 1, 1, null, null, NoneFeatureConfiguration.INSTANCE));
    }

    @Test
    void aScatteredStructureHasOneChunkPerCell() {
        Scattered feature = new Scattered();
        assertEquals(20, feature.cellSize1152(null));
        assertEquals(1, new Of114().cellSize1152(null));
        ChunkPos chosen = feature.potentialChunk1152(null, 45, -3);
        assertEquals(chosen, feature.potentialChunk1152(null, 59, -20));
        assertEquals(2, Math.floorDiv(chosen.x, 20));
        assertEquals(-1, Math.floorDiv(chosen.z, 20));
        assertTrue(chosen.x < 52 && chosen.z < -8, "the separation stays free");
    }

    @Test
    void itsStructureSetIsNative() throws Exception {
        JsonObject set = Structures1171.everyChunkSet("examplemod:tower");
        assertEquals("examplemod:tower", set.getAsJsonArray("structures").get(0).getAsJsonObject().get("structure").getAsString());
        JsonObject json = set.getAsJsonObject("placement");
        assertEquals("legacyconnector:feature_chunk", json.get("type").getAsString());
        FeatureChunkPlacement1152 placement = FeatureChunkPlacement1152.CODEC.codec().parse(JsonOps.INSTANCE, json).getOrThrow();
        assertEquals("examplemod:tower", placement.structure().toString());
        var every = FeatureChunkPlacement1152.class.getDeclaredMethod("isPlacementChunk", net.minecraft.world.level.chunk.ChunkGeneratorStructureState.class,
                int.class, int.class);
        every.setAccessible(true);
        assertEquals(true, every.invoke(placement, null, 17, 23), "every chunk may hold it, the structure decides");
        assertEquals(new ChunkPos(17, 23), placement.getPotentialStructureChunk(1L, 17, 23));
    }

    @Test
    void aStartIsAskedForItsOwnWorkOnce() {
        assertTrue(StructureStart1171.overridesPlacement(Start.class));
        assertFalse(StructureStart1171.overridesPlacement(StructureStart1171.INVALID_START.getClass()));
        Start start = (Start) new Of114().getStartFactory().create(new Of114(), 1, 2, null, BoundingBox.infinite(), 0, 5L);
        var piece = new net.minecraft.world.level.levelgen.structure.structures.BuriedTreasurePieces.BuriedTreasurePiece(new net.minecraft.core.BlockPos(16, 64, 32));
        start.afterPlace(null, null, null, new LegacyRandomSource(1L), new BoundingBox(16, 0, 32, 31, 255, 47), new ChunkPos(1, 2), List.of(piece));
        assertEquals(1, start.asked);
        assertEquals(64, start.getBoundingBox().minY());
    }

    @Test
    void aStructureRegisteredAsAFeatureKeepsItsPlaceThere() {
        Of114 feature = new Of114();
        Object entry = LegacyStructureEntry1152.entry(Registries.FEATURE, feature);
        assertInstanceOf(net.minecraft.world.level.levelgen.feature.Feature.class, entry);
        assertSame(entry, LegacyStructureEntry1152.entry(Registries.FEATURE, feature));
        assertSame(feature, LegacyStructureEntry1152.unwrap(entry));
        assertSame(feature, LegacyStructureEntry1152.entry(Registries.STRUCTURE_TYPE, feature));
    }

    @Test
    void theRandomOfACheckIsAWorldgenRandomAgain() {
        WorldgenRandom game = new WorldgenRandom(new LegacyRandomSource(9L));
        assertSame(game, Random1182.worldgen(Random1182.random(game)));
        WorldgenRandom of = Random1182.worldgen(Random1182.random(new LegacyRandomSource(0L)));
        of.setLargeFeatureWithSalt(77L, 1, 2, 3);
        WorldgenRandom expected = new WorldgenRandom(new LegacyRandomSource(0L));
        expected.setLargeFeatureWithSalt(77L, 1, 2, 3);
        assertEquals(expected.nextInt(1000), of.nextInt(1000));
    }
}
