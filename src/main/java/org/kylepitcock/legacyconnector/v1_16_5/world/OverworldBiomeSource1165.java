package org.kylepitcock.legacyconnector.v1_16_5.world;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSourceParameterList;

/**
 * Forward stage A1: 1.16's {@code OverworldBiomeSource}, the overworld's biome source (1.16's biome layers). 1.18 replaced it with the multi-noise
 * source and its overworld preset, so this stand-in is that source, built over the biomes it is given: a mod's world type that makes one
 * ({@code new OverworldBiomeSource(seed, legacyBiomeInitLayer, largeBiomes, biomes)}, Botania's and SkyblockBuilder's sky worlds, Quark's realistic
 * type) gets the game's overworld biomes, and a mod's subclass (Lost Cities) is one too. 1.16's fields are kept for the mods that read them. Large
 * biomes were a layer setting in 1.16 and are a noise setting since 1.18, so they change nothing here. {@link #POSSIBLE_BIOMES} starts as the
 * preset's biomes; a mod that puts a list with its own biome back (Werewolves) adds that biome to the source's possible biomes, as 1.16 did, without
 * placing it. Saved under the layer's {@code legacyconnector:overworld_1165} (1.16's fields), so the world loads with the same source.
 */
public class OverworldBiomeSource1165 extends MultiNoiseBiomeSource {
    public static final MapCodec<OverworldBiomeSource1165> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.LONG.fieldOf("seed").stable().forGetter(s -> s.seed),
            Codec.BOOL.optionalFieldOf("legacy_biome_init_layer", false).forGetter(s -> s.legacyBiomeInitLayer),
            Codec.BOOL.optionalFieldOf("large_biomes", false).forGetter(s -> s.largeBiomes),
            RegistryOps.retrieveGetter(Registries.BIOME)).apply(i, i.stable((seed, legacy, large, getter) -> new OverworldBiomeSource1165(seed, legacy, large, getter, null))));

    /** 1.16's {@code POSSIBLE_BIOMES}: the biomes the overworld could make. Mods replace the list with a copy that has their biome. */
    public static List<ResourceKey<Biome>> POSSIBLE_BIOMES = MultiNoiseBiomeSourceParameterList.Preset.OVERWORLD.usedBiomes().toList();

    protected final long seed;
    protected final boolean legacyBiomeInitLayer;
    protected final boolean largeBiomes;
    /** 1.16's {@code biomes}: the registry the source was made with (null for a source read back from a saved world). */
    protected final Registry<Biome> biomes;
    private final HolderGetter<Biome> getter;

    /** 1.16's {@code OverworldBiomeSource(seed, legacyBiomeInitLayer, largeBiomes, biomes)}. */
    public OverworldBiomeSource1165(long seed, boolean legacyBiomeInitLayer, boolean largeBiomes, Registry<Biome> biomes) {
        this(seed, legacyBiomeInitLayer, largeBiomes, biomes.asLookup(), biomes);
    }

    private OverworldBiomeSource1165(long seed, boolean legacyBiomeInitLayer, boolean largeBiomes, HolderGetter<Biome> getter, Registry<Biome> biomes) {
        super(Either.left(new MultiNoiseBiomeSourceParameterList(MultiNoiseBiomeSourceParameterList.Preset.OVERWORLD, getter).parameters()));
        this.seed = seed;
        this.legacyBiomeInitLayer = legacyBiomeInitLayer;
        this.largeBiomes = largeBiomes;
        this.getter = getter;
        this.biomes = biomes;
    }

    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return CODEC;
    }

    /** The preset's biomes, and those a mod added to {@link #POSSIBLE_BIOMES} (when they exist). */
    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        Set<Holder<Biome>> all = new LinkedHashSet<>();
        super.collectPossibleBiomes().forEach(all::add);
        List<ResourceKey<Biome>> extra = new ArrayList<>(POSSIBLE_BIOMES);
        for (ResourceKey<Biome> key : extra) {
            if (key != null) getter.get(key).ifPresent(all::add);
        }
        return all.stream();
    }
}
