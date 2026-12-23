package org.kylepitcock.legacyconnector.v1_14_4.migrate;

import com.google.common.collect.ImmutableSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.LegacyRandomSource;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import org.kylepitcock.legacyconnector.v1_15_2.world.Generation1152;
import org.kylepitcock.legacyconnector.v1_16_5.world.FeatureConfigs1165;
import org.kylepitcock.legacyconnector.v1_18_2.migrate.Random1182;
import org.kylepitcock.legacyconnector.v1_18_2.migrate.Villagers1182;

/** Constructors of 1.14 that 1.15 changed. */
public final class Leftovers1144 {
    private Leftovers1144() {}

    /** The sound of work belonged to the workplace in 1.14, not to the profession: a mod's profession stays silent. */
    public static SoundEvent noSound() {
        return null;
    }

    @SuppressWarnings("rawtypes")
    public static VillagerProfession profession(String name, PoiType jobSite, ImmutableSet requestedItems, ImmutableSet secondaryPoi) {
        return Villagers1182.newProfession(name, jobSite, requestedItems, secondaryPoi, noSound());
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static PoiType poiType(String name, Set states, int tickets, SoundEvent sound, int range) {
        return Villagers1182.newPoiType(name, states, tickets, range);
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    public static PoiType poiType(String name, Set states, int tickets, SoundEvent sound, Predicate predicate, int range) {
        return Villagers1182.newPoiType(name, states, tickets, predicate, range);
    }

    /** {@code new PerlinNoise(random, octaves)}: the octaves from 0 down. The mod's random gives the seed, and is read on by nobody else in the constructor. */
    public static PerlinNoise perlin(Random random, int octaves) {
        WorldgenRandom source = new WorldgenRandom(new LegacyRandomSource(0L)) {
            @Override
            public int next(int bits) {
                return random.nextInt() >>> 32 - bits;
            }
        };
        return Generation1152.perlin(source, octaves - 1, 0);
    }

    public static SimpleBlockConfiguration simpleBlock(BlockState state, BlockState[] placeOn, BlockState[] placeIn, BlockState[] placeUnder) {
        return FeatureConfigs1165.simpleBlock(state, List.of(placeOn), List.of(placeIn), List.of(placeUnder));
    }

    public static double getValue(PerlinNoise noise, double x, double y, double z) {
        return noise.getValue(x, y, z) * largest(noise);
    }

    @SuppressWarnings("deprecation")
    public static double getValue(PerlinNoise noise, double x, double y, double z, double yScale, double yMax, boolean useFixedY) {
        return noise.getValue(x, y, z, yScale, yMax, useFixedY) * largest(noise);
    }

    /** 2^octaves - 1; the octave noises are counted from the highest down, null past the last. */
    private static double largest(PerlinNoise noise) {
        int octaves = noise.noiseLevels.length;
        return Math.pow(2.0, octaves) - 1.0;
    }

    /** {@code ForgeConfig.CLIENT.forgeLightPipelineEnabled}; here because a server has that configuration object too. */
    public static net.neoforged.neoforge.common.ModConfigSpec.BooleanValue lightPipeline(net.neoforged.neoforge.common.NeoForgeConfig.Client config) {
        return config.experimentalForgeLightPipelineEnabled;
    }
}
