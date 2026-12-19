package org.kylepitcock.legacyconnector.v1_16_5.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import java.util.stream.IntStream;
import it.unimi.dsi.fastutil.doubles.DoubleArrayList;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.WorldgenRandom;
import net.minecraft.world.level.levelgen.carver.WorldCarver;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.CountConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.DiskConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.RandomBooleanFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.ReplaceBlockConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.WeightedStateProvider;
import net.minecraft.world.level.levelgen.placement.CarvingMaskPlacement;
import net.minecraft.world.level.levelgen.placement.PlacementModifier;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockMatchTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.ProcessorRule;
import net.minecraft.world.level.levelgen.synth.PerlinNoise;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.v1_17_1.world.CarvingMaskDecoratorConfiguration1171;
import org.kylepitcock.legacyconnector.v1_17_1.world.ConfiguredDecorator1171;
import org.kylepitcock.legacyconnector.v1_17_1.world.DecoratedFeature1171;
import org.kylepitcock.legacyconnector.v1_17_1.world.FeatureDecorator1171;
import org.kylepitcock.legacyconnector.v1_17_1.world.FeaturesDecorators1171;
import org.kylepitcock.legacyconnector.v1_17_1.world.Placements1171;
import org.kylepitcock.legacyconnector.v1_17_1.world.WeightedStateProvider1171;

/** Helpers behind the 1.16 world generation rows of round 10 (fork D: features, configurations, decorators, noise, carvers, processors). */
class WorldgenRound10D1165Test {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    // ---- decorators ------------------------------------------------------------------------------------------------------------------------------------

    @Test
    void configuredDecoratorKeepsDecoratorAndConfiguration() {
        CarvingMaskDecoratorConfiguration1171 config = new CarvingMaskDecoratorConfiguration1171(GenerationStep.Carving.AIR, 0.5F);
        @SuppressWarnings({"unchecked", "rawtypes"})
        ConfiguredDecorator1171 made = new ConfiguredDecorator1171((FeatureDecorator1171) FeatureDecorator1171.CARVING_MASK, config);
        assertSame(config, made.config());
        assertSame(FeatureDecorator1171.CARVING_MASK, made.decorator());
        assertEquals(2, made.modifiers().size());
        ConfiguredDecorator1171 plain = ConfiguredDecorator1171.of();
        assertNull(plain.decorator());
        assertNull(plain.config());
    }

    @Test
    void configuredDecoratorCodecRoundTripsItsModifiers() {
        ConfiguredDecorator1171 square = ConfiguredDecorator1171.of(net.minecraft.world.level.levelgen.placement.InSquarePlacement.spread());
        var json = ConfiguredDecorator1171.CODEC.encodeStart(JsonOps.INSTANCE, square).getOrThrow();
        ConfiguredDecorator1171 back = ConfiguredDecorator1171.CODEC.parse(JsonOps.INSTANCE, json).getOrThrow();
        assertEquals(1, back.modifiers().size());
    }

    @Test
    void carvingMaskKeepsTheProbability() {
        @SuppressWarnings({"unchecked", "rawtypes"})
        List<PlacementModifier> always = ((FeatureDecorator1171) FeatureDecorator1171.CARVING_MASK)
                .configured(new CarvingMaskDecoratorConfiguration1171(GenerationStep.Carving.AIR)).modifiers();
        assertEquals(1, always.size());
        assertInstanceOf(CarvingMaskPlacement.class, always.get(0));
        @SuppressWarnings({"unchecked", "rawtypes"})
        List<PlacementModifier> some = ((FeatureDecorator1171) FeatureDecorator1171.CARVING_MASK)
                .configured(new CarvingMaskDecoratorConfiguration1171(GenerationStep.Carving.LIQUID, 0.02F)).modifiers();
        assertEquals(2, some.size());
        assertInstanceOf(Placements1171.ProbabilityFilter.class, some.get(1));
    }

    @Test
    void fireIsACountSpreadAndHeightRange() {
        assertEquals(3, FeaturesDecorators1171.FIRE.modifiers().size());
    }

    // ---- noise -----------------------------------------------------------------------------------------------------------------------------------------

    @Test
    void legacyPerlinNoiseIsBuiltFromTheRandomAsBefore() {
        PerlinNoise a = Noises1165.perlin(new WorldgenRandom(new net.minecraft.world.level.levelgen.LegacyRandomSource(42L)), IntStream.rangeClosed(-3, 0));
        PerlinNoise b = Noises1165.perlin(new WorldgenRandom(new net.minecraft.world.level.levelgen.LegacyRandomSource(42L)), List.of(-3, -2, -1, 0));
        assertEquals(a.getValue(1.5, 2.5, 3.5), b.getValue(1.5, 2.5, 3.5), 0.0);
        assertNotNull(Noises1165.normal(new WorldgenRandom(new net.minecraft.world.level.levelgen.LegacyRandomSource(1L)), -3, new DoubleArrayList(new double[] {1.0, 1.0})));
    }

    @Test
    void largeFeatureSeedIsReturned() {
        WorldgenRandom random = new WorldgenRandom(new net.minecraft.world.level.levelgen.LegacyRandomSource(0L));
        long seed = Noises1165.setLargeFeatureWithSalt(random, 12345L, 3, -7, 10387312);
        assertEquals(3L * 341873128712L + -7L * 132897987541L + 12345L + 10387312L, seed);
    }

    // ---- features --------------------------------------------------------------------------------------------------------------------------------------

    @Test
    void isDirtIs116sList() {
        assertTrue(Features1165.isDirt(Blocks.PODZOL));
        assertTrue(Features1165.isDirt(Blocks.MYCELIUM));
        assertFalse(Features1165.isDirt(Blocks.ROOTED_DIRT));
        assertFalse(Features1165.isDirt(Blocks.FARMLAND));
    }

    @Test
    void noSurfaceOreBecomesTheOreDiscardingOnAir() {
        OreConfiguration ore = new OreConfiguration(new BlockMatchTest(Blocks.STONE), Blocks.DIAMOND_ORE.defaultBlockState(), 8);
        ConfiguredFeature<?, ?> made = Features1165.configured(Features1165.NO_SURFACE_ORE, ore);
        assertSame(Feature.ORE, made.feature());
        assertEquals(1.0F, ((OreConfiguration) made.config()).discardChanceOnAirExposure);
        assertNull(Features1165.configured(Feature.ORE, ore));
    }

    @Test
    void codecsAreCodecs() {
        assertNotNull(Features1165.configuredCodec(Feature.ORE));
        assertNotNull(Features1165.treeDecoratorCodec(net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecoratorType.BEEHIVE));
    }

    // ---- configurations --------------------------------------------------------------------------------------------------------------------------------

    @Test
    void diskKeepsStateAndTargets() {
        DiskConfiguration disk = FeatureConfigs1165.disk(Blocks.SAND.defaultBlockState(), UniformInt.of(2, 6), 2,
                List.of(Blocks.DIRT.defaultBlockState(), Blocks.GRASS_BLOCK.defaultBlockState()));
        assertSame(Blocks.SAND.defaultBlockState(), FeatureConfigs1165.diskState(disk));
        assertEquals(2, FeatureConfigs1165.diskTargets(disk).size());
        DiskConfiguration other = org.kylepitcock.legacyconnector.v1_19_2.migrate.Worldgen1192.diskConfiguration(Blocks.CLAY.defaultBlockState(), ConstantInt.of(2), 1, List.of());
        assertSame(Blocks.CLAY.defaultBlockState(), FeatureConfigs1165.diskState(other));
        assertTrue(FeatureConfigs1165.diskTargets(other).isEmpty());
    }

    @Test
    void randomBooleanTakesSuppliers() {
        ConfiguredFeature<?, ?> a = new ConfiguredFeature<>(Feature.NO_OP, NoneFeatureConfiguration.INSTANCE);
        ConfiguredFeature<?, ?> b = new ConfiguredFeature<>(Feature.NO_OP, NoneFeatureConfiguration.INSTANCE);
        Supplier<?> sa = () -> a;
        Supplier<?> sb = () -> b;
        RandomBooleanFeatureConfiguration config = FeatureConfigs1165.randomBoolean(sa, sb);
        assertSame(a, config.featureTrue.value().feature().value());
        assertSame(b, config.featureFalse.value().feature().value());
    }

    @Test
    void countOfUniformIntAnswersAUniformInt() {
        CountConfiguration count = FeatureConfigs1165.count(UniformInt.of(1, 3));
        assertEquals(1, FeatureConfigs1165.countUniform(count).getMinValue());
        assertEquals(3, FeatureConfigs1165.countUniform(count).getMaxValue());
        assertEquals(4, FeatureConfigs1165.countUniform(new CountConfiguration(4)).getMaxValue());
    }

    @Test
    void simpleBlockConditionsBecomeAFilter() {
        SimpleBlockConfiguration config = FeatureConfigs1165.simpleBlock(Blocks.DEAD_BUSH.defaultBlockState(), List.of(Blocks.SAND.defaultBlockState()),
                List.of(Blocks.AIR.defaultBlockState()), List.of(Blocks.AIR.defaultBlockState()));
        ConfiguredFeature<?, ?> made = Features1165.configured(Feature.SIMPLE_BLOCK, config);
        assertSame(DecoratedFeature1171.INSTANCE, made.feature());
        DecoratedFeature1171.Config decorated = (DecoratedFeature1171.Config) made.config();
        assertInstanceOf(Placements1171.StateConditions.class, decorated.placement().get(0));
        // the same configuration made the 1.18 way has no conditions
        assertNull(Features1165.configured(Feature.SIMPLE_BLOCK, new SimpleBlockConfiguration(
                net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider.simple(Blocks.DEAD_BUSH))));
    }

    @Test
    void replaceBlockStateIsTheFirstTarget() {
        ReplaceBlockConfiguration config = new ReplaceBlockConfiguration(Blocks.STONE.defaultBlockState(), Blocks.GOLD_ORE.defaultBlockState());
        assertSame(Blocks.GOLD_ORE.defaultBlockState(), FeatureConfigs1165.replaceState(config));
    }

    @Test
    void weightedListCopiesTheEntries() {
        WeightedStateProvider provider = WeightedStateProvider1171.add(WeightedStateProvider1171.create(), Blocks.STONE.defaultBlockState(), 3);
        var list = FeatureConfigs1165.weightedList(provider);
        assertEquals(1, list.stream().count());
    }

    // ---- carvers ---------------------------------------------------------------------------------------------------------------------------------------

    @Test
    void gameCarverReplaceablesStartAs116sAndKeepAdditions() {
        Set<Block> cave = Carvers1165.replaceableBlocks(WorldCarver.CAVE);
        assertTrue(cave.contains(Blocks.STONE));
        Set<Block> nether = Carvers1165.replaceableBlocks(WorldCarver.NETHER_CAVE);
        assertTrue(nether.contains(Blocks.NETHERRACK));
        java.util.HashSet<Block> more = new java.util.HashSet<>(cave);
        more.add(Blocks.CALCITE);
        Carvers1165.setReplaceableBlocks(WorldCarver.CAVE, more);
        assertTrue(Carvers1165.replaceableBlocks(WorldCarver.CAVE).contains(Blocks.CALCITE));
    }

    @Test
    void underwaterCarversCarveWhatTheyDidIn116() {
        UnderwaterCaveWorldCarver1165 cave = new UnderwaterCaveWorldCarver1165(null);
        assertTrue(cave.canReplaceBlock(Blocks.WATER.defaultBlockState()));
        assertTrue(cave.canReplaceBlock(Blocks.OBSIDIAN.defaultBlockState()));
        assertFalse(cave.hasWater(null, 0, 0, 0, 0, 0, 0, 0, 0));
        assertTrue(new UnderwaterCanyonWorldCarver1165(null).canReplaceBlock(Blocks.SAND.defaultBlockState()));
    }

    @Test
    void emptyCarverConfigurationAlwaysStarts() {
        assertEquals(1.0F, NoneCarverConfiguration1165.INSTANCE.probability);
        assertSame(NoneCarverConfiguration1165.INSTANCE, NoneCarverConfiguration1165.CODEC.parse(JsonOps.INSTANCE, new com.google.gson.JsonObject()).getOrThrow());
    }

    // ---- processors ------------------------------------------------------------------------------------------------------------------------------------

    @Test
    void gildedBlackstoneRulesAre116s() {
        ProcessorRule add = Processors1165.addGildedBlackstone("ADD_GILDED_BLACKSTONE");
        ProcessorRule remove = Processors1165.removeGildedBlackstone("REMOVE_GILDED_BLACKSTONE");
        assertNotNull(add);
        assertNotNull(remove);
    }

    @Test
    void processorTypeNameTakesTheCallingNamespace() {
        // outside mod loading no mod is active: 1.16's vanilla namespace
        assertEquals("minecraft", Processors1165.callingNamespace());
    }
}
