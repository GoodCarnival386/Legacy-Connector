package org.kylebeep.legacyconnector.v1_16_5.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.util.valueproviders.ConstantFloat;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.biome.BiomeSpecialEffects;
import net.minecraft.world.level.biome.FixedBiomeSource;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.minecraft.world.level.levelgen.carver.CarverDebugSettings;
import net.minecraft.world.level.levelgen.carver.CaveCarverConfiguration;
import net.minecraft.world.level.levelgen.carver.ConfiguredWorldCarver;
import net.minecraft.world.level.levelgen.carver.WorldCarver;
import net.minecraft.world.level.levelgen.heightproviders.UniformHeight;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * 1.16's carving step of a generator that never wrote one ({@link GeneratorBridge1165#defaultCarvers}, also 1.16's terrain's carving step): the carvers
 * the biomes list, seeded per chunk as 1.16 seeded them, with no aquifer (no water appears) and nothing when the biomes list no carver.
 */
class DefaultCarvers1165Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** A biome whose generation lists {@code carver} (or nothing) for the air step. */
    private static Biome biome(ConfiguredWorldCarver<?> carver) {
        BiomeGenerationSettings.PlainBuilder generation = new BiomeGenerationSettings.PlainBuilder();
        if (carver != null) generation.addCarver(GenerationStep.Carving.AIR, Holder.direct(carver));
        return new Biome.BiomeBuilder().hasPrecipitation(false).temperature(0.5F).downfall(0.5F)
                .specialEffects(new BiomeSpecialEffects.Builder().fogColor(0).waterColor(0).waterFogColor(0).skyColor(0).build())
                .mobSpawnSettings(MobSpawnSettings.EMPTY).generationSettings(generation.build()).build();
    }

    /** A cave carver that starts in every chunk, between y 10 and 60, through stone. */
    private static ConfiguredWorldCarver<CaveCarverConfiguration> cave() {
        return new ConfiguredWorldCarver<>(WorldCarver.CAVE, new CaveCarverConfiguration(1.0F,
                UniformHeight.of(VerticalAnchor.absolute(10), VerticalAnchor.absolute(60)), ConstantFloat.of(1.0F), VerticalAnchor.absolute(-64),
                CarverDebugSettings.DEFAULT, HolderSet.direct(Block::builtInRegistryHolder, Blocks.STONE), ConstantFloat.of(1.0F),
                ConstantFloat.of(1.0F), ConstantFloat.of(-0.7F)));
    }

    private record Carved(int air, int water, int masked, int caveAir, int lava, long hash) {}

    private static Carved carve(Biome biome, long seed) {
        return carve(biome, seed, new ChunkPos(2, -3), Blocks.STONE);
    }

    private static Carved carve(Biome biome, long seed, ChunkPos at, Block block) {
        MappedRegistry<Biome> registry = new MappedRegistry<>(Registries.BIOME, com.mojang.serialization.Lifecycle.stable());
        // a chunk's biome palettes start at plains: the test biome takes its key
        Holder<Biome> holder = Registry.registerForHolder(registry, net.minecraft.world.level.biome.Biomes.PLAINS, biome);
        LevelHeightAccessor height = LevelHeightAccessor.create(-64, 384);
        ProtoChunk chunk = new ProtoChunk(at, UpgradeData.EMPTY, height, registry, null);
        BlockState stone = block.defaultBlockState();
        for (int y = 0; y < 128; y++) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) chunk.getSection(chunk.getSectionIndex(y)).setBlockState(x, y & 15, z, stone, false);
            }
        }
        NoiseBasedChunkGenerator generator = new NoiseBasedChunkGenerator(new FixedBiomeSource(holder), Holder.direct(NoiseGeneratorSettings.dummy()));
        RandomState random = RandomState.create(NoiseGeneratorSettings.dummy(),
                net.minecraft.data.registries.VanillaRegistries.createLookup().lookupOrThrow(Registries.NOISE), seed);
        GeneratorBridge1165.carve(generator, RegistryAccess.EMPTY, seed, random, new BiomeManager((x, y, z) -> holder, seed),
                chunk, GenerationStep.Carving.AIR);
        int air = 0;
        int water = 0;
        int caveAir = 0;
        int lava = 0;
        long hash = 0;
        for (int y = 0; y < 128; y++) {
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    BlockState state = chunk.getSection(chunk.getSectionIndex(y)).getBlockState(x, y & 15, z);
                    if (state.isAir()) air++;
                    int kind = state.is(Blocks.CAVE_AIR) ? 1 : state.is(Blocks.LAVA) ? 2 : state == stone ? 0 : 3;
                    if (kind == 1) caveAir++;
                    if (kind == 2) lava++;
                    hash = hash * 31 + kind;
                    if (!state.getFluidState().isEmpty() && !state.is(Blocks.LAVA)) water++;
                }
            }
        }
        net.minecraft.world.level.chunk.CarvingMask mask = chunk.getCarvingMask(GenerationStep.Carving.AIR);
        int masked = mask == null ? 0 : (int) mask.stream(chunk.getPos()).count();
        return new Carved(air, water, masked, caveAir, lava, hash);
    }

    @Test
    void theBiomesCarversCarve() {
        Carved carved = carve(biome(cave()), 12345L);
        assertTrue(carved.air() > 0, "the caves opened the stone");
        assertEquals(0, carved.water(), "no aquifer: a carved cell is air, never water");
        assertTrue(carved.masked() >= carved.air(), "every opened cell is in the carving mask");
        // seeded per chunk from the world seed, as 1.16 did: the same seed carves the same, another seed elsewhere
        assertEquals(carved, carve(biome(cave()), 12345L));
        assertNotEquals(carved.air(), carve(biome(cave()), 54321L).air());
    }

    @Test
    void noCarverNoCaves() {
        Carved carved = carve(biome(null), 12345L);
        assertEquals(0, carved.air());
        assertEquals(0, carved.masked());
    }

    /**
     * The caves and canyons of 1.21.1's plains and the caves of its nether wastes, in the land of a 1.16 generator: block for block what 1.16.5's own
     * carver classes make of the same chunk of rock with the same seed (they were run for these numbers). 1.21.1's plains list a second cave carver
     * 1.16 did not have.
     */
    @Test
    void theGamesCarversAreThoseOf1165() {
        var biomes = net.minecraft.data.registries.VanillaRegistries.createLookup().lookupOrThrow(Registries.BIOME);
        Biome plains = biomes.getOrThrow(net.minecraft.world.level.biome.Biomes.PLAINS).value();
        Biome nether = biomes.getOrThrow(net.minecraft.world.level.biome.Biomes.NETHER_WASTES).value();
        same(plains, Blocks.STONE, 12345L, 2, -3, 601, 55, 7380209448347518129L);
        same(plains, Blocks.STONE, 54321L, 2, -3, 999, 65, 5045862162748179435L);
        same(plains, Blocks.STONE, 1710L, -20, 0, 198, 513, 6732027571075148600L);
        same(plains, Blocks.STONE, 1710L, -13, 5, 3064, 1054, -4774735250243215418L);
        same(plains, Blocks.STONE, 1710L, 1, 15, 504, 42, 6700343077241033376L);
        same(plains, Blocks.STONE, 1710L, 15, 25, 0, 0, 0L);
        same(nether, Blocks.NETHERRACK, 1710L, -20, 0, 130, 5, 609572953819820650L);
        same(nether, Blocks.NETHERRACK, 1710L, -6, 10, 209, 51, -7118437107393254191L);
        same(nether, Blocks.NETHERRACK, 1710L, 1, 15, 433, 0, -8684518267762111539L);
    }

    private static void same(Biome biome, Block rock, long seed, int x, int z, int caveAir, int lava, long hash) {
        Carved carved = carve(biome, seed, new ChunkPos(x, z), rock);
        assertEquals(List.of(caveAir, lava, hash), List.of(carved.caveAir(), carved.lava(), carved.hash()), rock + " " + seed + " " + x + "," + z);
    }
}
