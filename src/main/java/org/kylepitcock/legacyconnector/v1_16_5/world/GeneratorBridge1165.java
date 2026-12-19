package org.kylepitcock.legacyconnector.v1_16_5.world;

import java.util.List;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.random.WeightedRandomList;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.blending.Blender;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Forward stage A1, the generation steps of 1.16 chunk generators. A 1.16 mod's generator ({@code extends ChunkGenerator} or
 * {@code NoiseChunkGenerator}) overrides the steps in their 1.16 shapes, which 1.21.1's {@code ChunkStatusTasks} never calls. The loader gives each
 * such class the 1.21.1-shaped method, which runs the mod's (rows in forward/1.16.5/mc-bridges.tsv), so the mod's generator runs inside 1.21.1's
 * pipeline as it ran inside 1.16's:
 * <ul>
 *   <li>{@code buildSurfaceAndBedrock(region, chunk)} is {@code buildSurface(region, structures, randomState, chunk)};</li>
 *   <li>{@code fillFromNoise(level, structures, chunk)} is {@code fillFromNoise(blender, randomState, structures, chunk)}: the level is the one the
 *       structure manager was made for ({@code forWorldGenRegion}: the generation region, as 1.16 passed), the answer the chunk, filled
 *       ({@link #fillFromNoise});</li>
 *   <li>{@code applyCarvers(seed, biomes, chunk, step)} is {@code applyCarvers(region, seed, randomState, biomes, structures, chunk, step)}: 1.21.1
 *       still carves per step (air, then liquid). The region, random state and structures are kept for the step's thread while the mod's method
 *       runs, so its {@code super.applyCarvers(...)} reaches vanilla's carvers with them ({@link #applyCarvers});</li>
 *   <li>{@code applyBiomeDecoration(region, structures)}: 1.21.1 passes the region as a {@code WorldGenLevel} and the chunk ({@link #region});</li>
 *   <li>{@code createStructures(registries, structures, chunk, templates, seed)}: the seed is the structure state's level seed ({@link #seed});</li>
 *   <li>{@code createBiomes(biomeRegistry, chunk)}: the biome registry of the structure manager's level, the answer the chunk
 *       ({@link #createBiomes});</li>
 *   <li>{@code getBaseHeight(x, z, type)}, {@code getSpawnHeight()}: 1.21.1's take the level height and random state, which a 1.16 generator never
 *       read;</li>
 *   <li>{@code getBaseColumn(x, z)}: a 1.16 {@code NoiseColumn} is 1.21.1's (made at y 0, forward/1.16.5/mc-calls.tsv); any other block getter is
 *       read over the level's height ({@link #baseColumn});</li>
 *   <li>{@code getMobsAt(biome, ...)}: the holder's biome, the list as a weighted list ({@link #biome}, {@link #spawners}).</li>
 * </ul>
 * {@code getSeaLevel}, {@code getGenDepth}, {@code spawnOriginalMobs} and {@code createReferences} kept their shapes. 1.21.1 added two abstract
 * methods a 1.16 generator never wrote (forward/1.16.5/mc-defaults.tsv): {@code getMinY} answers 0 (1.16 worlds start at y 0),
 * {@code addDebugScreenInfo} adds nothing (1.16's F3 screen showed nothing from the generator). {@code codec()} answered a {@code Codec} until
 * 1.20.5 (stage D's row). Calls of these 1.16 methods that reach Minecraft's own implementation ({@code super.fillFromNoise(...)}) are rows in
 * forward/1.16.5/mc-calls.tsv ({@link Generators1165}). A mod step that throws is logged once per class and leaves the chunk as it is: a generator
 * must never throw.
 */
public final class GeneratorBridge1165 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/1.16.5");
    private static final Set<String> FAILED = ConcurrentHashMap.newKeySet();

    private GeneratorBridge1165() {}

    /** The 1.16 {@code fillFromNoise} a generator class declares (the class implements this; the loader adds it). */
    public interface Fill {
        void fillFromNoise(LevelAccessor level, StructureManager structures, ChunkAccess chunk);
    }

    /** The 1.16 {@code getBaseColumn}. */
    public interface Column {
        BlockGetter getBaseColumn(int x, int z);
    }

    /** The 1.16 {@code applyCarvers}. */
    public interface Carvers {
        void applyCarvers(long seed, net.minecraft.world.level.biome.BiomeManager biomes, ChunkAccess chunk,
                net.minecraft.world.level.levelgen.GenerationStep.Carving step);
    }

    /** The 1.16 {@code createBiomes}. */
    public interface Biomes {
        void createBiomes(Registry<Biome> biomes, ChunkAccess chunk);
    }

    /** The level a structure manager was made for: the generation region for {@code forWorldGenRegion}'s, as 1.16 passed it. */
    static LevelAccessor levelOf(StructureManager structures) {
        return structures == null ? null : ((org.kylepitcock.legacyconnector.mixin.StructureManagerLevelAccess) structures).legacyconnector$level();
    }

    private static void failed(Object generator, String step, Throwable t) {
        String key = generator.getClass().getName() + "." + step;
        if (FAILED.add(key)) LOG.error("The 1.16 chunk generator {} failed in {}; the chunk keeps what it has", generator.getClass().getName(), step, t);
    }

    /** {@code fillFromNoise(blender, randomState, structures, chunk)} of a 1.16 generator: its {@code fillFromNoise(level, structures, chunk)}. */
    public static CompletableFuture<ChunkAccess> fillFromNoise(Object generator, Blender blender, RandomState random, StructureManager structures,
            ChunkAccess chunk) {
        try {
            ((Fill) generator).fillFromNoise(levelOf(structures), structures, chunk);
        } catch (RuntimeException | LinkageError e) {
            failed(generator, "fillFromNoise", e);
        }
        return CompletableFuture.completedFuture(chunk);
    }

    /** {@code createBiomes(randomState, blender, structures, chunk)} of a 1.16 generator: its {@code createBiomes(biomeRegistry, chunk)}. */
    public static CompletableFuture<ChunkAccess> createBiomes(Object generator, RandomState random, Blender blender, StructureManager structures,
            ChunkAccess chunk) {
        try {
            Registry<Biome> biomes = structures == null ? net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer().registryAccess().registryOrThrow(Registries.BIOME)
                    : structures.registryAccess().registryOrThrow(Registries.BIOME);
            ((Biomes) generator).createBiomes(biomes, chunk);
        } catch (RuntimeException | LinkageError e) {
            failed(generator, "createBiomes", e);
        }
        return CompletableFuture.completedFuture(chunk);
    }

    /** {@code getBaseColumn(x, z, height, randomState)} of a 1.16 generator: its {@code getBaseColumn(x, z)} as a column. */
    public static NoiseColumn baseColumn(Object generator, int x, int z, LevelHeightAccessor height, RandomState random) {
        BlockGetter getter;
        try {
            getter = ((Column) generator).getBaseColumn(x, z);
        } catch (RuntimeException | LinkageError e) {
            failed(generator, "getBaseColumn", e);
            getter = null;
        }
        return column(getter, x, z, height);
    }

    /** A 1.16 block getter of one column as 1.21.1's column. */
    static NoiseColumn column(Object getter, int x, int z, LevelHeightAccessor height) {
        if (getter instanceof NoiseColumn column) return column;   // 1.16 new NoiseColumn(states) is 1.21.1's
        if (getter instanceof Generators1165.ColumnGetter wrapped) return wrapped.column();
        int minY = height == null ? 0 : height.getMinBuildHeight();
        int size = height == null ? 256 : height.getHeight();
        BlockState[] states = new BlockState[size];
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < size; i++) {
            BlockState s = null;
            if (getter instanceof BlockGetter g) {
                try {
                    s = g.getBlockState(pos.set(x, minY + i, z));
                } catch (RuntimeException e) {
                    s = null;
                }
            }
            states[i] = s == null ? Blocks.AIR.defaultBlockState() : s;
        }
        return new NoiseColumn(minY, states);
    }

    /** The generation region 1.21.1 passes to {@code applyBiomeDecoration} as a {@code WorldGenLevel} (1.16 typed it as the region). */
    public static WorldGenRegion region(WorldGenLevel level) {
        return level instanceof WorldGenRegion region ? region : null;
    }

    /** The world seed 1.16 passed to {@code createStructures}. */
    public static long seed(ChunkGeneratorStructureState state) {
        return state == null ? 0L : state.getLevelSeed();
    }

    /** The biome of a holder (1.16 {@code getMobsAt} took the biome). */
    public static Biome biome(Holder<Biome> holder) {
        return holder == null ? null : holder.value();
    }

    /** 1.16's spawn list as 1.18's weighted list. */
    public static WeightedRandomList<MobSpawnSettings.SpawnerData> spawners(List<MobSpawnSettings.SpawnerData> list) {
        return list == null ? WeightedRandomList.create() : WeightedRandomList.create(list);
    }

    /** The 1.21.1 arguments of the 1.16 carver step running on this thread, for its super call (1.16's took no region). */
    private record CarverStep(WorldGenRegion region, RandomState random, StructureManager structures) {}

    private static final ThreadLocal<CarverStep> CARVING = new ThreadLocal<>();

    /** {@code applyCarvers(region, seed, randomState, biomes, structures, chunk, step)} of a 1.16 generator: its {@code applyCarvers(seed, biomes, chunk, step)}. */
    public static void applyCarvers(Object generator, WorldGenRegion region, long seed, RandomState random, net.minecraft.world.level.biome.BiomeManager biomes,
            StructureManager structures, ChunkAccess chunk, net.minecraft.world.level.levelgen.GenerationStep.Carving step) {
        CarverStep was = CARVING.get();
        CARVING.set(new CarverStep(region, random, structures));
        try {
            ((Carvers) generator).applyCarvers(seed, biomes, chunk, step);
        } catch (RuntimeException | LinkageError e) {
            failed(generator, "applyCarvers", e);
        } finally {
            if (was == null) CARVING.remove(); else CARVING.set(was);
        }
    }

    // --- calls of the 1.16 steps that reach Minecraft's own implementation (super calls, calls on another generator): rows in forward/1.16.5/mc-calls.tsv

    private static RandomState randomState(net.minecraft.world.level.chunk.ChunkGenerator generator) {
        return org.kylepitcock.legacyconnector.v1_18_2.world.structure.Generators1182.randomState(generator);
    }

    /** 1.16 {@code generator.buildSurfaceAndBedrock(region, chunk)}. */
    public static void buildSurfaceAndBedrock(net.minecraft.world.level.chunk.ChunkGenerator generator, WorldGenRegion region, ChunkAccess chunk) {
        generator.buildSurface(region, region.getLevel().structureManager().forWorldGenRegion(region), randomState(generator), chunk);
    }

    /** 1.16 {@code generator.fillFromNoise(level, structures, chunk)}: the chunk filled when it returns, as 1.16's. */
    public static void fillFromNoise(net.minecraft.world.level.chunk.ChunkGenerator generator, LevelAccessor level, StructureManager structures, ChunkAccess chunk) {
        Blender blender = level instanceof WorldGenRegion region ? Blender.of(region) : Blender.empty();
        generator.fillFromNoise(blender, randomState(generator), structures, chunk).join();
    }

    /** 1.16 {@code generator.applyCarvers(seed, biomes, chunk, step)}: with the region of the carver step that runs it (none outside a step: nothing). */
    public static void applyCarvers(net.minecraft.world.level.chunk.ChunkGenerator generator, long seed, net.minecraft.world.level.biome.BiomeManager biomes,
            ChunkAccess chunk, net.minecraft.world.level.levelgen.GenerationStep.Carving step) {
        CarverStep c = CARVING.get();
        if (c == null) {
            if (FAILED.add("carvers-outside-step")) LOG.warn("A 1.16 mod carves a chunk outside the carver step; 1.21.1's carvers need the generation region, so nothing is carved");
            return;
        }
        generator.applyCarvers(c.region(), seed, c.random() == null ? randomState(generator) : c.random(), biomes, c.structures(), chunk, step);
    }

    /** 1.16 {@code generator.applyBiomeDecoration(region, structures)}: the region's centre chunk, as 1.16 decorated. */
    public static void applyBiomeDecoration(net.minecraft.world.level.chunk.ChunkGenerator generator, WorldGenRegion region, StructureManager structures) {
        net.minecraft.world.level.ChunkPos centre = region.getCenter();
        generator.applyBiomeDecoration(region, region.getChunk(centre.x, centre.z), structures);
    }

    /** 1.16 {@code generator.createBiomes(biomeRegistry, chunk)}. */
    public static void createBiomes(net.minecraft.world.level.chunk.ChunkGenerator generator, Registry<Biome> biomes, ChunkAccess chunk) {
        generator.createBiomes(randomState(generator), Blender.empty(), null, chunk).join();
    }

    /** 1.16 {@code generator.createStructures(registries, structures, chunk, templates, seed)}: the level's structure state (it holds the seed). */
    public static void createStructures(net.minecraft.world.level.chunk.ChunkGenerator generator, net.minecraft.core.RegistryAccess registries,
            StructureManager structures, ChunkAccess chunk, net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager templates, long seed) {
        LevelAccessor level = levelOf(structures);
        net.minecraft.server.level.ServerLevel server = level instanceof net.minecraft.server.level.ServerLevel s ? s
                : level instanceof WorldGenRegion r ? r.getLevel() : null;
        if (server == null) return;
        generator.createStructures(registries, server.getChunkSource().getGeneratorState(), structures, chunk, templates);
    }

    /** {@code getMinY()} of a 1.16 generator: 1.16 worlds started at y 0. */
    public static int getMinY(Object generator) {
        return 0;
    }

    /** {@code addDebugScreenInfo(lines, randomState, pos)} of a 1.16 generator: nothing (1.16 showed nothing from the generator). */
    public static void addDebugScreenInfo(Object generator, List<String> lines, RandomState random, BlockPos pos) {
    }
}
