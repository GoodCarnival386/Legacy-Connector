package org.kylepitcock.legacyconnector.v1_16_5.world;

import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterLists;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.ForgeWorldType1165;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The overworld generator of a world made with a Forge 36 world type ({@code ForgeWorldType}; preset written by {@link WorldTypePresets1165}). 1.16
 * built the type's generator from the world seed ({@code createChunkGenerator(biomes, settings, seed)}: Biomes O' Plenty's and TerraForged's biome
 * layers are seeded from it), but 1.21.1 decodes a world preset without a seed. This generator decodes from the type's id alone and builds the mod's
 * generator in {@link #createState}, the first call that carries the world's seed (one per seed, kept), then forwards every generator method to it, so
 * each world of the type gets its own seeded layout. Its biome source forwards to the mod generator's.
 * <p>
 * Before {@code createState} (the server asks a few heights while it builds the level) the generator of the running server's world seed answers. A type
 * that is gone or whose factory throws leaves the world with vanilla's overworld generator (logged once): a generator must never throw.
 */
public final class WorldTypeGenerator1165 extends ChunkGenerator {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/1.16.5");

    public static final MapCodec<WorldTypeGenerator1165> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ResourceLocation.CODEC.fieldOf("world_type").forGetter(g -> g.worldType))
            .apply(i, WorldTypeGenerator1165::new));

    private final ResourceLocation worldType;
    final Map<Long, ChunkGenerator> bySeed = new ConcurrentHashMap<>();
    private volatile ChunkGenerator current;

    public WorldTypeGenerator1165(ResourceLocation worldType) {
        this(worldType, new Source[1]);
    }

    private WorldTypeGenerator1165(ResourceLocation worldType, Source[] source) {
        super(source[0] = new Source(worldType));
        this.worldType = worldType;
        source[0].owner = this;
    }

    public ResourceLocation worldType() {
        return worldType;
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    /** The mod's generator of {@code seed}, built once. */
    ChunkGenerator forSeed(long seed) {
        ChunkGenerator g = bySeed.computeIfAbsent(seed, this::build);
        current = g;
        return g;
    }

    /** The generator of this world: the one {@link #createState} chose, else the running server's seed's, else null (no server yet). */
    ChunkGenerator delegate() {
        ChunkGenerator g = current;
        if (g != null) return g;
        MinecraftServer server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null || server.getWorldData() == null) return null;
        return forSeed(server.getWorldData().worldGenOptions().seed());
    }

    private ChunkGenerator build(long seed) {
        MinecraftServer server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        RegistryAccess registries = server != null ? server.registryAccess() : null;
        ChunkGenerator built = null;
        Object type = Registries1165.worldType(worldType);
        if (registries != null && type instanceof ForgeWorldType1165 forge) {
            try {
                Registry<Biome> biomes = registries.registryOrThrow(Registries.BIOME);
                Registry<NoiseGeneratorSettings> settings = registries.registryOrThrow(Registries.NOISE_SETTINGS);
                built = forge.createChunkGenerator(biomes, settings, seed, "");
                if (built != null) LOG.info("World type {}: the mod's generator {} for seed {}", worldType, built.getClass().getName(), seed);
            } catch (RuntimeException | LinkageError e) {
                LOG.error("World type {} could not build its generator for seed {}; the world uses the vanilla overworld generator", worldType, seed, e);
            }
        } else {
            LOG.warn("World type {} {}; the world uses the vanilla overworld generator", worldType,
                    registries == null ? "was asked for a generator without a server" : "is not registered by any loaded mod");
        }
        if (built == null && registries != null) built = vanilla(registries);
        return built;
    }

    private static ChunkGenerator vanilla(RegistryAccess registries) {
        try {
            var parameters = registries.lookupOrThrow(Registries.MULTI_NOISE_BIOME_SOURCE_PARAMETER_LIST).getOrThrow(MultiNoiseBiomeSourceParameterLists.OVERWORLD);
            var settings = registries.lookupOrThrow(Registries.NOISE_SETTINGS).getOrThrow(NoiseGeneratorSettings.OVERWORLD);
            return new NoiseBasedChunkGenerator(MultiNoiseBiomeSource.createFromPreset(parameters), settings);
        } catch (RuntimeException e) {
            LOG.error("The vanilla overworld generator could not be built", e);
            return null;
        }
    }

    // --- the seeded step and everything forwarded ---

    @Override
    public ChunkGeneratorStructureState createState(HolderLookup<StructureSet> structureSets, RandomState random, long seed) {
        ChunkGenerator g = forSeed(seed);
        if (g == null) return super.createState(structureSets, random, seed);
        logLayout(g, random, seed);
        return g.createState(structureSets, random, seed);
    }

    /** One line per world: the biomes at eight points 1024 blocks apart, so worlds of one type with different seeds can be told apart in a log. */
    private void logLayout(ChunkGenerator g, RandomState random, long seed) {
        try {
            StringBuilder s = new StringBuilder();
            for (int i = 0; i < 8; i++) {
                Holder<Biome> biome = g.getBiomeSource().getNoiseBiome(i * 256, 16, 0, random.sampler());
                if (i > 0) s.append(", ");
                s.append(biome.unwrapKey().map(k -> k.location().toString()).orElse("?"));
            }
            LOG.info("World type {} with seed {}: biomes along x (every 1024 blocks) {}", worldType, seed, s);
        } catch (RuntimeException | LinkageError e) {
            LOG.debug("World type {}: biome sample failed", worldType, e);
        }
    }

    @Override
    public void refreshFeaturesPerStep() {
        ChunkGenerator g = current;
        if (g != null) g.refreshFeaturesPerStep();
    }

    @Override
    public void validate() {
        ChunkGenerator g = delegate();
        if (g != null) g.validate();
    }

    @Override
    public Optional<ResourceKey<MapCodec<? extends ChunkGenerator>>> getTypeNameForDataFixer() {
        return Optional.empty();
    }

    @Override
    public CompletableFuture<ChunkAccess> createBiomes(RandomState random, Blender blender, StructureManager structures, ChunkAccess chunk) {
        ChunkGenerator g = delegate();
        return g != null ? g.createBiomes(random, blender, structures, chunk) : CompletableFuture.completedFuture(chunk);
    }

    @Override
    public void applyCarvers(WorldGenRegion level, long seed, RandomState random, BiomeManager biomes, StructureManager structures, ChunkAccess chunk,
            GenerationStep.Carving step) {
        ChunkGenerator g = delegate();
        if (g != null) g.applyCarvers(level, seed, random, biomes, structures, chunk, step);
    }

    @Override
    public Pair<BlockPos, Holder<Structure>> findNearestMapStructure(ServerLevel level, HolderSet<Structure> structure, BlockPos pos, int radius,
            boolean skipKnown) {
        ChunkGenerator g = delegate();
        return g != null ? g.findNearestMapStructure(level, structure, pos, radius, skipKnown) : null;
    }

    @Override
    public void applyBiomeDecoration(WorldGenLevel level, ChunkAccess chunk, StructureManager structures) {
        ChunkGenerator g = delegate();
        if (g != null) g.applyBiomeDecoration(level, chunk, structures);
    }

    @Override
    public void buildSurface(WorldGenRegion level, StructureManager structures, RandomState random, ChunkAccess chunk) {
        ChunkGenerator g = delegate();
        if (g != null) g.buildSurface(level, structures, random, chunk);
    }

    @Override
    public void spawnOriginalMobs(WorldGenRegion level) {
        ChunkGenerator g = delegate();
        if (g != null) g.spawnOriginalMobs(level);
    }

    @Override
    public int getSpawnHeight(LevelHeightAccessor level) {
        ChunkGenerator g = delegate();
        return g != null ? g.getSpawnHeight(level) : 64;
    }

    @Override
    public BiomeSource getBiomeSource() {
        ChunkGenerator g = delegate();
        return g != null ? g.getBiomeSource() : biomeSource;
    }

    @Override
    public int getGenDepth() {
        ChunkGenerator g = delegate();
        return g != null ? g.getGenDepth() : 384;
    }

    @Override
    public WeightedRandomList<MobSpawnSettings.SpawnerData> getMobsAt(Holder<Biome> biome, StructureManager structures, MobCategory category,
            BlockPos pos) {
        ChunkGenerator g = delegate();
        return g != null ? g.getMobsAt(biome, structures, category, pos) : biome.value().getMobSettings().getMobs(category);
    }

    @Override
    public void createStructures(RegistryAccess registries, ChunkGeneratorStructureState state, StructureManager structures, ChunkAccess chunk,
            StructureTemplateManager templates) {
        ChunkGenerator g = delegate();
        if (g != null) g.createStructures(registries, state, structures, chunk, templates);
    }

    @Override
    public void createReferences(WorldGenLevel level, StructureManager structures, ChunkAccess chunk) {
        ChunkGenerator g = delegate();
        if (g != null) g.createReferences(level, structures, chunk);
    }

    @Override
    public CompletableFuture<ChunkAccess> fillFromNoise(Blender blender, RandomState random, StructureManager structures, ChunkAccess chunk) {
        ChunkGenerator g = delegate();
        return g != null ? g.fillFromNoise(blender, random, structures, chunk) : CompletableFuture.completedFuture(chunk);
    }

    @Override
    public int getSeaLevel() {
        ChunkGenerator g = delegate();
        return g != null ? g.getSeaLevel() : 63;
    }

    @Override
    public int getMinY() {
        ChunkGenerator g = delegate();
        return g != null ? g.getMinY() : -64;
    }

    @Override
    public int getBaseHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        ChunkGenerator g = delegate();
        return g != null ? g.getBaseHeight(x, z, type, level, random) : level.getMinBuildHeight();
    }

    @Override
    public NoiseColumn getBaseColumn(int x, int z, LevelHeightAccessor height, RandomState random) {
        ChunkGenerator g = delegate();
        return g != null ? g.getBaseColumn(x, z, height, random)
                : new NoiseColumn(height.getMinBuildHeight(), new net.minecraft.world.level.block.state.BlockState[0]);
    }

    @Override
    public int getFirstFreeHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        ChunkGenerator g = delegate();
        return g != null ? g.getFirstFreeHeight(x, z, type, level, random) : level.getMinBuildHeight();
    }

    @Override
    public int getFirstOccupiedHeight(int x, int z, Heightmap.Types type, LevelHeightAccessor level, RandomState random) {
        ChunkGenerator g = delegate();
        return g != null ? g.getFirstOccupiedHeight(x, z, type, level, random) : level.getMinBuildHeight() - 1;
    }

    @Override
    public void addDebugScreenInfo(List<String> info, RandomState random, BlockPos pos) {
        info.add("1.16 world type: " + worldType);
        ChunkGenerator g = delegate();
        if (g != null) g.addDebugScreenInfo(info, random, pos);
    }

    @Override
    @SuppressWarnings("deprecation")
    public BiomeGenerationSettings getBiomeGenerationSettings(Holder<Biome> biome) {
        ChunkGenerator g = delegate();
        return g != null ? g.getBiomeGenerationSettings(biome) : biome.value().getGenerationSettings();
    }

    /**
     * The biome source the generator was constructed with (1.21.1's field is final and set before the mod's generator exists): the mod generator's
     * source, forwarded. Its codec writes the world type, like the generator's.
     */
    public static final class Source extends BiomeSource {
        public static final MapCodec<Source> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                ResourceLocation.CODEC.fieldOf("world_type").forGetter(s -> s.worldType))
                .apply(i, Source::new));

        private final ResourceLocation worldType;
        private volatile WorldTypeGenerator1165 owner;

        Source(ResourceLocation worldType) {
            this.worldType = worldType;
        }

        private BiomeSource target() {
            WorldTypeGenerator1165 o = owner;
            ChunkGenerator g = o == null ? null : o.delegate();
            return g == null ? null : g.getBiomeSource();
        }

        @Override
        protected MapCodec<? extends BiomeSource> codec() {
            return CODEC;
        }

        @Override
        protected Stream<Holder<Biome>> collectPossibleBiomes() {
            BiomeSource t = target();
            return t == null ? Stream.empty() : t.possibleBiomes().stream();
        }

        @Override
        public Set<Holder<Biome>> possibleBiomes() {
            BiomeSource t = target();
            return t == null ? Set.of() : t.possibleBiomes();
        }

        @Override
        public Set<Holder<Biome>> getBiomesWithin(int x, int y, int z, int radius, Climate.Sampler sampler) {
            BiomeSource t = target();
            return t == null ? Set.of() : t.getBiomesWithin(x, y, z, radius, sampler);
        }

        @Override
        public Pair<BlockPos, Holder<Biome>> findBiomeHorizontal(int x, int y, int z, int radius, Predicate<Holder<Biome>> filter,
                net.minecraft.util.RandomSource random, Climate.Sampler sampler) {
            BiomeSource t = target();
            return t == null ? null : t.findBiomeHorizontal(x, y, z, radius, filter, random, sampler);
        }

        @Override
        public Pair<BlockPos, Holder<Biome>> findClosestBiome3d(BlockPos pos, int radius, int horizontalStep, int verticalStep,
                Predicate<Holder<Biome>> filter, Climate.Sampler sampler, net.minecraft.world.level.LevelReader level) {
            BiomeSource t = target();
            return t == null ? null : t.findClosestBiome3d(pos, radius, horizontalStep, verticalStep, filter, sampler, level);
        }

        @Override
        public Pair<BlockPos, Holder<Biome>> findBiomeHorizontal(int x, int y, int z, int radius, int increment, Predicate<Holder<Biome>> filter,
                net.minecraft.util.RandomSource random, boolean findClosest, Climate.Sampler sampler) {
            BiomeSource t = target();
            return t == null ? null : t.findBiomeHorizontal(x, y, z, radius, increment, filter, random, findClosest, sampler);
        }

        @Override
        public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
            BiomeSource t = target();
            if (t != null) return t.getNoiseBiome(x, y, z, sampler);
            MinecraftServer server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
            return server.registryAccess().registryOrThrow(Registries.BIOME).getHolderOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS);
        }

        @Override
        public void addDebugInfo(List<String> info, BlockPos pos, Climate.Sampler sampler) {
            BiomeSource t = target();
            if (t != null) t.addDebugInfo(info, pos, sampler);
        }
    }
}
