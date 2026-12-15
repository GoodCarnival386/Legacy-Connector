package org.kylepitcock.legacyconnector.v1_18_2.world.structure;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSpawnOverride;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * Minecraft 1.18.2's {@code StructureFeature}: a kind of structure with a configuration codec, a piece generator supplier and a post placement step.
 * 1.19 split it into {@link StructureType} (the registry entry, with the codec of the structure) and {@link Structure} (the configured structure).
 * This stand-in is both the type a mod registers (into {@code minecraft:worldgen/structure_type}, where 1.18.2's {@code STRUCTURE_FEATURE} registry
 * went) and the factory of its configured structures ({@link ConfiguredStructureFeature1182}). Its codec reads 1.18.2's configured structure data
 * ({@code "config": {...}}) inside 1.21.1's structure file, which the loader writes from the mod's {@code configured_structure_feature} files.
 */
public class StructureFeature1182<C extends FeatureConfiguration> implements StructureType<ConfiguredStructureFeature1182<C>> {
    /** 1.18.2's {@code StructureFeature.STEP}: the generation step of each structure feature (mods put theirs in it). */
    public static final Map<StructureFeature1182<?>, GenerationStep.Decoration> STEP = new ConcurrentHashMap<>();

    private final PieceGeneratorSupplier1182<C> pieceGenerator;
    private final PostPlacementProcessor1182 postPlacementProcessor;
    private final MapCodec<ConfiguredStructureFeature1182<C>> codec;

    public StructureFeature1182(Codec<C> configCodec, PieceGeneratorSupplier1182<C> pieceGenerator) {
        this(configCodec, pieceGenerator, PostPlacementProcessor1182.NONE);
    }

    public StructureFeature1182(Codec<C> configCodec, PieceGeneratorSupplier1182<C> pieceGenerator, PostPlacementProcessor1182 postPlacementProcessor) {
        this.pieceGenerator = pieceGenerator;
        this.postPlacementProcessor = postPlacementProcessor == null ? PostPlacementProcessor1182.NONE : postPlacementProcessor;
        this.codec = RecordCodecBuilder.mapCodec(i -> i.group(
                Structure.settingsCodec(i),
                configCodec.fieldOf("config").forGetter(s -> s.config)
        ).apply(i, (settings, config) -> new ConfiguredStructureFeature1182<>(this, config, settings)));
    }

    @Override
    public MapCodec<ConfiguredStructureFeature1182<C>> codec() {
        return codec;
    }

    /** 1.18.2's {@code configuredStructureCodec()}. */
    public Codec<ConfiguredStructureFeature1182<C>> configuredStructureCodec() {
        return codec.codec();
    }

    /** The generation step (1.18.2: {@link #STEP}, surface structures when a mod put none). */
    public GenerationStep.Decoration step() {
        return STEP.getOrDefault(this, GenerationStep.Decoration.SURFACE_STRUCTURES);
    }

    public PieceGeneratorSupplier1182<C> pieceGeneratorSupplier() {
        return pieceGenerator;
    }

    public PostPlacementProcessor1182 getPostPlacementProcessor() {
        return postPlacementProcessor;
    }

    public ConfiguredStructureFeature1182<C> configured(C config, TagKey<Biome> biomes) {
        return configured(config, biomes, false, Map.of());
    }

    public ConfiguredStructureFeature1182<C> configured(C config, TagKey<Biome> biomes, boolean adaptNoise) {
        return configured(config, biomes, adaptNoise, Map.of());
    }

    public ConfiguredStructureFeature1182<C> configured(C config, TagKey<Biome> biomes, Map<MobCategory, StructureSpawnOverride> spawnOverrides) {
        return configured(config, biomes, false, spawnOverrides);
    }

    public ConfiguredStructureFeature1182<C> configured(C config, TagKey<Biome> biomes, boolean adaptNoise, Map<MobCategory, StructureSpawnOverride> spawnOverrides) {
        HolderSet<Biome> set = org.kylepitcock.legacyconnector.v1_19_2.migrate.BuiltinRegistries1192.tag(Registries.BIOME, biomes);
        return new ConfiguredStructureFeature1182<>(this, config, set, adaptNoise, spawnOverrides);
    }
}
