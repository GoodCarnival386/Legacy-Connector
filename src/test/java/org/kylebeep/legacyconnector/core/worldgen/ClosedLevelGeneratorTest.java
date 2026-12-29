package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;

/** A closed level is let go for good: the generator made for it is not made again by the question for its biomes. */
class ClosedLevelGeneratorTest {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** A generator of a mod's dimension, asked while the server is still the current one (it is until the server's last event is over). */
    static final class OfTheWorld extends SeededChunkGenerator {
        int made;

        OfTheWorld() {
            super(new Source(CodeDimensionGenerator.SOURCE_CODEC));
        }

        @Override
        protected MapCodec<? extends ChunkGenerator> codec() {
            return CodeDimensionGenerator.CODEC;
        }

        @Override
        protected String describe() {
            return "a mod's dimension";
        }

        @Override
        protected ChunkGenerator delegate() {
            return bySeed.isEmpty() ? forSeed(5L) : bySeed.get(5L);
        }

        @Override
        protected ChunkGenerator build(long seed) {
            made++;
            var lookup = VanillaRegistries.createLookup();
            return new NoiseBasedChunkGenerator(new FixedBiomeSource(lookup.lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS)),
                    lookup.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD));
        }
    }

    @Test
    void theGeneratorOfAClosedLevelIsNotMadeAgain() throws ReflectiveOperationException {
        OfTheWorld generator = new OfTheWorld();
        generator.forSeed(5L);
        assertFalse(generator.bySeed.isEmpty());
        LevelBoundGenerator.closed(Allocated.withGenerator(generator));
        assertTrue(generator.bySeed.isEmpty(), "what was made from the level is gone");
        assertEquals(1, generator.made);
    }

    @Test
    void closingALevelDoesNotBuildAnUnusedGenerator() throws ReflectiveOperationException {
        OfTheWorld generator = new OfTheWorld();
        LevelBoundGenerator.closed(Allocated.withGenerator(generator));
        assertTrue(generator.bySeed.isEmpty());
        assertEquals(0, generator.made, "closing must not call the lazy biome-source getter");
    }
}
