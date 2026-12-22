package org.kylepitcock.legacyconnector.v1_15_2.world;

import com.mojang.serialization.MapCodec;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.Climate;
import org.kylepitcock.legacyconnector.v1_16_5.world.Biomes1165;

/**
 * The super class of a biome source a 1.15 mod makes ({@code extends BiomeProvider}, {@code super(Set<Biome>)}; {@code SuperStandIn1165Pass} puts it
 * between): the mod answers biomes for {@code getNoiseBiome(x, y, z)}, the game asks for their registered holders.
 */
public abstract class LegacyBiomeSource1152 extends BiomeSource {
    protected final Set<Biome> possibleBiomes;

    protected LegacyBiomeSource1152(Set<Biome> biomes) {
        this.possibleBiomes = new java.util.HashSet<>(biomes);
    }

    /** 1.15's question: the biome of a cell of 4x4x4 blocks. */
    public abstract Biome getNoiseBiome(int x, int y, int z);

    /** The height the end's terrain takes from its biome source (0 elsewhere). */
    public float getHeightValue(int x, int z) {
        return 0.0F;
    }

    @Override
    public Holder<Biome> getNoiseBiome(int x, int y, int z, Climate.Sampler sampler) {
        return Biomes1165.holder(getNoiseBiome(x, y, z));
    }

    @Override
    protected Stream<Holder<Biome>> collectPossibleBiomes() {
        return possibleBiomes.stream().filter(java.util.Objects::nonNull).map(Biomes1165::holder);
    }

    /** Never written: the dimension's file names the mod's dimension ({@code CodeDimensionGenerator}), not its source. */
    @Override
    protected MapCodec<? extends BiomeSource> codec() {
        return MapCodec.unit(this);
    }
}
