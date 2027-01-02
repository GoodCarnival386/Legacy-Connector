package org.kylebeep.legacyconnector.v1_18_2.world;

import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.DensityFunctions;
import net.minecraft.world.level.levelgen.NoiseChunk;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.NoiseRouter;
import net.minecraft.world.level.levelgen.NoiseSettings;
import net.minecraft.world.level.levelgen.PositionalRandomFactory;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.world.level.levelgen.SurfaceSystem;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.WorldGenerationContext;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.synth.BlendedNoise;
import net.minecraft.world.level.levelgen.synth.NormalNoise;
import org.kylebeep.legacyconnector.v1_18_2.world.structure.Generators1182;
import org.kylebeep.legacyconnector.v1_20_1.migrate.MigrateContext;

/**
 * Forward stage B (1.18.2 to 1.19.2): the seeded noise a 1.18.2 noise generator held ({@code router}, {@code sampler}, {@code surfaceSystem}) and
 * the calls that took it. 1.19 builds all of it per world in the level's {@link RandomState}; a 1.18.2 generator's reads get the parts of the state of
 * the world it generates (Generators1182.randomState), which was made from the same settings and the same seed.
 */
public final class NoiseChunks1182 {
    private NoiseChunks1182() {
    }

    /** {@code noiseGenerator.router} (1.18.2 field) and {@code router()}. */
    public static NoiseRouter router(ChunkGenerator generator) {
        return Generators1182.randomState(generator).router();
    }

    /** {@code noiseGenerator.sampler} (1.18.2 field). */
    public static Climate.Sampler sampler(ChunkGenerator generator) {
        return Generators1182.randomState(generator).sampler();
    }

    /** {@code noiseGenerator.surfaceSystem} (1.18.2 field). */
    public static SurfaceSystem surfaceSystem(ChunkGenerator generator) {
        return Generators1182.randomState(generator).surfaceSystem();
    }

    /** Per surface system: the noises and random factories handed out, as the world's {@code RandomState} caches its own. */
    private static final java.util.Map<SurfaceSystem, java.util.Map<Object, Object>> SURFACE_CACHE =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    private static java.util.Map<Object, Object> surfaceCache(SurfaceSystem system) {
        return SURFACE_CACHE.computeIfAbsent(system, s -> new java.util.concurrent.ConcurrentHashMap<>());
    }

    /**
     * {@code surfaceSystem.getOrCreateNoise(key)} (1.18.2; mods' surface rules reached it through an access transformer): 1.19 moved it to
     * {@code RandomState}. The surface system holds the positional random its random state made the noises from ({@code noiseRandom}), so the noise is
     * the one {@code RandomState.getOrCreateNoise} returns: {@code Noises.instantiate(noises, random, key)}.
     */
    public static NormalNoise getOrCreateNoise(SurfaceSystem system, net.minecraft.resources.ResourceKey<NormalNoise.NoiseParameters> key) {
        return (NormalNoise) surfaceCache(system).computeIfAbsent(key, k -> net.minecraft.world.level.levelgen.Noises.instantiate(
                MigrateContext.registryOrVanilla(Registries.NOISE).asLookup(), system.noiseRandom, key));
    }

    /** {@code surfaceSystem.getOrCreateRandomFactory(id)} (1.18.2): {@code RandomState.getOrCreateRandomFactory} since 1.19, made from the same random. */
    public static net.minecraft.world.level.levelgen.PositionalRandomFactory getOrCreateRandomFactory(SurfaceSystem system,
            net.minecraft.resources.ResourceLocation id) {
        return (net.minecraft.world.level.levelgen.PositionalRandomFactory) surfaceCache(system).computeIfAbsent(id,
                k -> system.noiseRandom.fromHashOf(id).forkPositional());
    }

    /** {@code noiseGenerator.noises} (1.18.2 field): the world's noise parameters. */
    public static Registry<NormalNoise.NoiseParameters> noises(ChunkGenerator generator) {
        return MigrateContext.registryOrVanilla(Registries.NOISE);
    }

    /**
     * {@code settings.createNoiseRouter(noises, seed)} (1.18.2): the router of a random state made from the settings, the noise parameters and the seed,
     * as 1.19's {@code RandomState} builds it.
     */
    public static NoiseRouter createNoiseRouter(NoiseGeneratorSettings settings, Registry<NormalNoise.NoiseParameters> noises, long seed) {
        Registry<NormalNoise.NoiseParameters> params = noises != null ? noises : MigrateContext.registryOrVanilla(Registries.NOISE);
        return RandomState.create(settings, params.asLookup(), seed).router();
    }

    /**
     * {@code router.spawnTarget()} (1.18.2): 1.19 keeps the spawn climate in the noise settings. The settings of the loaded level whose state has this
     * router, else the overworld's ({@code OverworldBiomeBuilder.spawnTarget()}, which 1.18.2's overworld routers held).
     */
    public static java.util.List<Climate.ParameterPoint> spawnTarget(NoiseRouter router) {
        net.minecraft.server.MinecraftServer server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            for (net.minecraft.server.level.ServerLevel level : server.getAllLevels()) {
                if (level.getChunkSource().randomState().router() == router
                        && level.getChunkSource().getGenerator() instanceof net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator noise) {
                    return noise.generatorSettings().value().spawnTarget();
                }
            }
        }
        return new net.minecraft.world.level.biome.OverworldBiomeBuilder().spawnTarget();
    }

    /**
     * {@code chunk.getOrCreateNoiseChunk(router, beardifier, settings, fluidPicker, blender)} (1.18.2): 1.19 builds the noise chunk from the world's
     * random state (whose router the 1.18.2 generator passed) through a factory.
     */
    public static NoiseChunk getOrCreateNoiseChunk(ChunkAccess chunk, NoiseRouter router, Supplier<DensityFunctions.BeardifierOrMarker> beardifier,
            NoiseGeneratorSettings settings, Aquifer.FluidPicker fluidPicker, Blender blender) {
        RandomState state = stateFor(router, settings);
        return chunk.getOrCreateNoiseChunk(c -> NoiseChunk.forChunk(c, state, beardifier.get(), settings, fluidPicker, blender));
    }

    /** Per router a mod's generator made itself: the random state that runs it. */
    private static final java.util.Map<NoiseRouter, RandomState> ROUTER_STATES = new java.util.IdentityHashMap<>();

    /**
     * The random state of a noise chunk over {@code router}. 1.18.2 handed the noise chunk its router; 1.21.1 takes a random state's. The world's own
     * router keeps the world's state. A router the mod composed (its own density functions added to the terrain) gets a state made from the settings with
     * that router, with the world's seed.
     */
    private static RandomState stateFor(NoiseRouter router, NoiseGeneratorSettings settings) {
        RandomState world = Generators1182.randomState(null);
        if (router == null || world.router() == router) return world;
        synchronized (ROUTER_STATES) {
            return ROUTER_STATES.computeIfAbsent(router, r -> RandomState.create(new NoiseGeneratorSettings(settings.noiseSettings(), settings.defaultBlock(),
                    settings.defaultFluid(), r, settings.surfaceRule(), settings.spawnTarget(), settings.seaLevel(), settings.disableMobGeneration(),
                    settings.aquifersEnabled(), settings.oreVeinsEnabled(), settings.useLegacyRandomSource()),
                    MigrateContext.registryOrVanilla(Registries.NOISE).asLookup(), ChunkGenerators1182.seed(null)));
        }
    }

    /**
     * A column's chunk has no structure terrain (the game's own marker for that is not visible here). Held by a class of its own, made on first use: a
     * marker is a game class, and this one must load without the game's.
     */
    private static final class NoStructures {
        static final DensityFunctions.BeardifierOrMarker MARKER = new DensityFunctions.BeardifierOrMarker() {
            @Override
            public double compute(DensityFunction.FunctionContext context) {
                return 0.0D;
            }

            @Override
            public double minValue() {
                return 0.0D;
            }

            @Override
            public double maxValue() {
                return 0.0D;
            }
        };
    }

    /**
     * {@code NoiseChunk.forColumn(x, z, minCellY, cellCountY, router, settings, fluidPicker)} (1.18.2): the noise chunk of one column of cells, which
     * 1.19 builds with its constructor.
     */
    public static NoiseChunk forColumn(int x, int z, int minCellY, int cellCountY, NoiseRouter router, NoiseGeneratorSettings settings,
            Aquifer.FluidPicker fluidPicker) {
        NoiseSettings noise = settings.noiseSettings();
        int cellHeight = noise.getCellHeight();
        return new NoiseChunk(1, stateFor(router, settings), x, z, NoiseSettings.create(minCellY * cellHeight, cellCountY * cellHeight,
                noise.noiseSizeHorizontal(), noise.noiseSizeVertical()), NoStructures.MARKER, settings, fluidPicker, Blender.empty());
    }

    /** {@code router.aquiferPositionalRandomFactory()} (1.18.2): the world's random state's since 1.19. */
    public static PositionalRandomFactory aquiferPositionalRandomFactory(NoiseRouter router) {
        return Generators1182.randomState(null).aquiferRandom();
    }

    /** {@code router.oreVeinsPositionalRandomFactory()} (1.18.2): the world's random state's since 1.19. */
    public static PositionalRandomFactory oreVeinsPositionalRandomFactory(NoiseRouter router) {
        return Generators1182.randomState(null).oreRandom();
    }

    /**
     * {@code new SurfaceSystem(noises, defaultBlock, seaLevel, seed, algorithm)} (1.18.2): 1.19 takes the random state its noises come from and the
     * positional random made from the seed.
     */
    public static SurfaceSystem newSurfaceSystem(Registry<NormalNoise.NoiseParameters> noises, BlockState defaultBlock, int seaLevel, long seed,
            WorldgenRandom.Algorithm algorithm) {
        Registry<NormalNoise.NoiseParameters> params = noises != null ? noises : MigrateContext.registryOrVanilla(Registries.NOISE);
        RandomState state = RandomState.create(NoiseGeneratorSettings.dummy(), params.asLookup(), seed);
        return new SurfaceSystem(state, defaultBlock, seaLevel, algorithm.newInstance(seed).forkPositional());
    }

    /** {@code surfaceSystem.buildSurface(biomeManager, biomes, legacyRandom, context, chunk, noiseChunk, rules)} (1.18.2): 1.19 takes the random state first. */
    public static void buildSurface(SurfaceSystem system, BiomeManager biomeManager, Registry<Biome> biomes, boolean useLegacyRandom,
            WorldGenerationContext context, ChunkAccess chunk, NoiseChunk noiseChunk, SurfaceRules.RuleSource rules) {
        system.buildSurface(Generators1182.randomState(null), biomeManager, biomes, useLegacyRandom, context, chunk, noiseChunk, rules);
    }

    /** {@code new SurfaceRules.Context(system, chunk, noiseChunk, biomeGetter, biomes, context)} (1.18.2): 1.19 takes the random state second. */
    public static SurfaceRules.Context surfaceContext(SurfaceSystem system, ChunkAccess chunk, NoiseChunk noiseChunk,
            Function<BlockPos, Holder<Biome>> biomeGetter, Registry<Biome> biomes, WorldGenerationContext context) {
        return new SurfaceRules.Context(system, Generators1182.randomState(null), chunk, noiseChunk, biomeGetter, biomes, context);
    }

    /**
     * {@code new BlendedNoise(random, sampling, cellWidth, cellHeight)} (1.18.2): 1.19 takes the sampling scales and factors and a smear factor, which
     * was the cell height (1.21.1 limits it to 1..8, as the data converter of 1.18.2 noise settings does).
     */
    public static BlendedNoise blendedNoise(RandomSource random, NoiseSamplingSettings1182 sampling, int cellWidth, int cellHeight) {
        return new BlendedNoise(random, sampling.xzScale(), sampling.yScale(), sampling.xzFactor(), sampling.yFactor(), smear(cellHeight));
    }

    /** The smear factor of a 1.18.2 blended noise of cells {@code cellHeight} blocks high (also a subclass's super call, forward/1.18.2/mc-calls.tsv). */
    public static double smear(int cellHeight) {
        return Math.max(1, Math.min(8, cellHeight));
    }
}
