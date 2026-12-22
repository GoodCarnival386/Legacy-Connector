package org.kylepitcock.legacyconnector.v1_14_4.migrate;

import com.mojang.datafixers.util.Pair;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.WeakHashMap;
import java.util.stream.IntStream;
import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ChunkSource;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.synth.PerlinSimplexNoise;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import org.kylepitcock.legacyconnector.v1_15_2.migrate.Biomes1152;
import org.kylepitcock.legacyconnector.v1_15_2.migrate.LegacyTagWrapper1152;
import org.kylepitcock.legacyconnector.v1_16_5.world.Biomes1165;
import org.kylepitcock.legacyconnector.v1_17_1.migrate.Tag1171;
import org.kylepitcock.legacyconnector.v1_17_1.world.structure.StructureFeature1171;
import org.kylepitcock.legacyconnector.v1_18_2.migrate.Random1182;

/** Small members 1.15 removed or gave another shape, both sides (forward/1.14.4/mc-calls.tsv, mc-fields.tsv, mc-bridges.tsv). */
public final class Misc1144 {
    private Misc1144() {}

    /** {@code player.stopSleepInBed(immediately, updateSleepers, setSpawn)}: the bed becomes the spawn point when lying down since 1.15. */
    public static void stopSleepInBed(Player player, boolean immediately, boolean updateSleepers, boolean setSpawn) {
        player.stopSleepInBed(immediately, updateSleepers);
    }

    /** {@code Block.equalsDirt(block)}: 1.14's dirt-like blocks, the {@code minecraft:dirt} tag now. */
    public static boolean equalsDirt(Block block) {
        return Feature.isDirt(block.defaultBlockState());
    }

    /** {@code BlockTags.DIRT_LIKE}. */
    public static Tag1171<?> dirtLike() {
        return LegacyTagWrapper1152.blockField("DIRT");
    }

    // the properties asked for so far per loot condition builder: 1.14 added them one by one, 1.15 takes them all at once
    private static final Map<LootItemBlockStatePropertyCondition.Builder, StatePropertiesPredicate.Builder> PROPERTIES = new WeakHashMap<>();

    /** {@code builder.withProperty(property, value)}. */
    public static LootItemBlockStatePropertyCondition.Builder withProperty(LootItemBlockStatePropertyCondition.Builder builder, Property<?> property, Comparable<?> value) {
        StatePropertiesPredicate.Builder all;
        synchronized (PROPERTIES) {
            all = PROPERTIES.computeIfAbsent(builder, b -> StatePropertiesPredicate.Builder.properties());
        }
        return builder.setProperties(all.hasProperty(property, name(property, value)));
    }

    @SuppressWarnings("unchecked")
    private static <T extends Comparable<T>> String name(Property<T> property, Comparable<?> value) {
        return property.getName((T) value);
    }

    /** {@code biome.addStructureStart(structure, config)}: 1.15 configures the structure first. */
    public static void addStructureStart(Biome biome, StructureFeature1171<?> structure, FeatureConfiguration config) {
        Biomes1152.addStructureStart(biome, configured(structure, config));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static net.minecraft.world.level.levelgen.feature.ConfiguredFeature<?, ?> configured(StructureFeature1171 structure, FeatureConfiguration config) {
        return Biomes1152.configuredStructure(structure, config);
    }

    /** {@code new PerlinSimplexNoise(random, levels)}: the octaves up to 0. */
    public static PerlinSimplexNoise noise(Random random, int levels) {
        return new PerlinSimplexNoise(Random1182.source(random), octaves(levels));
    }

    static List<Integer> octaves(int levels) {
        return IntStream.rangeClosed(1 - levels, 0).boxed().toList();
    }

    /** {@code noise.getValue(x, y)}. */
    public static double noiseValue(PerlinSimplexNoise noise, double x, double y) {
        return noise.getValue(x, y, false);
    }

    /** A mod slot's {@code getNoItemIcon()}: 1.14 named the sprite of the block atlas, 1.15 names the atlas too. */
    public static Pair<ResourceLocation, ResourceLocation> slotIcon(String sprite) {
        ResourceLocation id = sprite == null ? null : ResourceLocation.tryParse(sprite);
        return id == null ? null : Pair.of(InventoryMenu.BLOCK_ATLAS, id);
    }

    /** {@code fluidState.getRenderLayer()}. */
    public static BlockLayer1144 fluidStateLayer(FluidState state) {
        return Layers1144.fluidLayer(state.getType());
    }

    /** {@code chunkSource.getGenerator()}: the server's; null on a client, as 1.14 answered there. */
    public static ChunkGenerator getGenerator(ChunkSource chunks) {
        return chunks instanceof ServerChunkCache server ? server.getGenerator() : null;
    }

    /** {@code biomeSource.getBiome(pos)}: the biome of a block column (biomes are stored per four blocks since 1.15). */
    public static Biome getBiome(BiomeSource source, BlockPos pos) {
        return getBiome(source, pos.getX(), pos.getZ());
    }

    /** {@code biomeSource.getBiomesWithin(x, z, radius)}: the biomes of a square of block columns. */
    public static java.util.Set<Biome> getBiomesWithin(BiomeSource source, int x, int z, int radius) {
        return Biomes1165.getBiomesWithin(source, x, 64, z, radius);
    }

    public static Biome getBiome(BiomeSource source, int x, int z) {
        return Biomes1165.getNoiseBiome(source, x >> 2, 16, z >> 2);
    }
}
