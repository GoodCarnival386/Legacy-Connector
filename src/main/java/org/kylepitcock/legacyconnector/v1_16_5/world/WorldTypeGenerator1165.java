package org.kylepitcock.legacyconnector.v1_16_5.world;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Registry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import org.kylepitcock.legacyconnector.core.worldgen.SeededChunkGenerator;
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
public final class WorldTypeGenerator1165 extends SeededChunkGenerator {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/1.16.5");

    public static final MapCodec<WorldTypeGenerator1165> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            ResourceLocation.CODEC.fieldOf("world_type").forGetter(g -> g.worldType))
            .apply(i, WorldTypeGenerator1165::new));

    /** The biome source's codec: the world type, like the generator's. */
    public static final MapCodec<BiomeSource> SOURCE_CODEC = ResourceLocation.CODEC.fieldOf("world_type").xmap(
            id -> new WorldTypeGenerator1165(id).getBiomeSourceOfConstruction(), s -> ((WorldTypeGenerator1165) ((Source) s).owner()).worldType);

    private final ResourceLocation worldType;

    public WorldTypeGenerator1165(ResourceLocation worldType) {
        super(new Source(SOURCE_CODEC));
        this.worldType = worldType;
    }

    public ResourceLocation worldType() {
        return worldType;
    }

    /** The forwarding source the generator was made with (not the built generator's). */
    BiomeSource getBiomeSourceOfConstruction() {
        return biomeSource;
    }

    @Override
    protected MapCodec<? extends ChunkGenerator> codec() {
        return CODEC;
    }

    @Override
    protected String describe() {
        return "1.16 world type " + worldType;
    }

    @Override
    protected ChunkGenerator build(long seed) {
        RegistryAccess registries = serverRegistries();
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
        if (built == null) built = vanilla(registries);
        return built;
    }
}
