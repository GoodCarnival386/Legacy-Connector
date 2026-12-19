package org.kylepitcock.legacyconnector.v1_17_1.world.structure;

import com.mojang.serialization.Codec;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.kylepitcock.legacyconnector.v1_18_2.world.structure.Generators1182;
import org.kylepitcock.legacyconnector.v1_18_2.world.structure.PieceGeneratorSupplier1182;

/**
 * A vanilla structure feature of 1.16 and 1.17 ({@code StructureFeature.VILLAGE}, {@code MINESHAFT}, ...), seen by its 1.21.1 structures: 1.18 split
 * several features into one structure per variant (five villages, seven ruined portals), so the view lists their ids. Mods name these constants to
 * ask the world about vanilla structures ({@code getStructureAt(pos, true, StructureFeature.VILLAGE)}), to list them as terrain adapting, or to keep
 * them off their own placement grid; the view answers the questions and places nothing of its own.
 * <p>The vanilla features with a class of their own in 1.16 and 1.17 ({@code OceanMonumentFeature}, {@code SwamplandHutFeature}, ...) are subclasses:
 * their constant is such a view of that class (so {@code instanceof} and the constant's 1.16 type hold), and a mod's own subclass (made with the
 * codec alone) is a structure of its own that generates as 1.16's did. Such a mod structure names no vanilla structures; it matches the world's
 * structures of its own type.
 */
public class VanillaStructureFeature1171 extends StructureFeature1171<FeatureConfiguration> {
    private final String name;
    private final Set<ResourceLocation> structures;

    VanillaStructureFeature1171(String name, String... structures) {
        this(NoneFeatureConfiguration.CODEC, name, structures);
    }

    /** A view ({@code name} and the 1.21.1 structures given) or, with a null name, a mod's own structure of this class. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    protected VanillaStructureFeature1171(Codec<? extends FeatureConfiguration> codec, String name, String... structures) {
        super((Codec) codec);
        this.name = name;
        this.structures = java.util.Arrays.stream(structures).map(ResourceLocation::withDefaultNamespace).collect(Collectors.toUnmodifiableSet());
    }

    /** The ids of the 1.21.1 structures this feature became (none for a mod's own structure of this class). */
    public Set<ResourceLocation> structures() {
        return structures;
    }

    /** Whether this is the view of a vanilla feature (a constant), not a mod's own structure. */
    public boolean isVanillaView() {
        return name != null;
    }

    /** Whether a structure of the world is one of this feature's. */
    public boolean matches(Holder<Structure> structure) {
        if (!isVanillaView()) return structure.value().type() == this;
        return structure.unwrapKey().map(k -> structures.contains(k.location())).orElse(false);
    }

    @Override
    public StructureStartFactory1171<FeatureConfiguration> getStartFactory() {
        return new StructureStartFactory1171<>() {
            @Override
            public StructureStart1171<FeatureConfiguration> create(StructureFeature1171<FeatureConfiguration> feature, net.minecraft.world.level.ChunkPos chunk,
                    int references, long seed) {
                return new StructureStart1171<>(feature, chunk, references, seed) {};
            }
        };
    }

    @Override
    public String getFeatureName() {
        return name != null ? name : super.getFeatureName();
    }

    @Override
    public String toString() {
        return name != null ? "StructureFeature[" + name + "]" : super.toString();
    }

    // ------------------------------------------------------------------ what 1.16's vanilla features asked the generator

    private static PieceGeneratorSupplier1182.Context<?> context() {
        return StructureFeature1171.CURRENT.get();
    }

    /** The random state of the generator (the start being generated, else the generator's level). */
    static RandomState randomState(ChunkGenerator generator) {
        PieceGeneratorSupplier1182.Context<?> context = context();
        if (context != null && context.generation() != null) return context.generation().randomState();
        return Generators1182.randomState(generator);
    }

    /** The heights of the generator's world (the start being generated, else the generator's own). */
    static LevelHeightAccessor heights(ChunkGenerator generator) {
        PieceGeneratorSupplier1182.Context<?> context = context();
        if (context != null && context.heightAccessor() != null) return context.heightAccessor();
        return LevelHeightAccessor.create(generator.getMinY(), generator.getGenDepth());
    }

    /** 1.16's {@code generator.getFirstOccupiedHeight(x, z, WORLD_SURFACE_WG)}. */
    static int firstOccupiedHeight(ChunkGenerator generator, int x, int z) {
        return generator.getFirstOccupiedHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, heights(generator), randomState(generator));
    }

    /** 1.16's {@code biomeSource.getBiomesWithin(x, y, z, radius)}. */
    static Set<Holder<Biome>> biomesWithin(BiomeSource source, ChunkGenerator generator, int x, int y, int z, int radius) {
        return source.getBiomesWithin(x, y, z, radius, randomState(generator).sampler());
    }

    /**
     * 1.16's {@code biome.getGenerationSettings().isValidStart(feature)}: the biome is one of the structure's (1.21.1 lists a structure's biomes on the
     * structure; the start being generated knows them). Outside generation every biome is.
     */
    static boolean validStart(Holder<Biome> biome) {
        PieceGeneratorSupplier1182.Context<?> context = context();
        return context == null || context.validBiome() == null || context.validBiome().test(biome);
    }

    /** The level whose chunk generator {@code generator} is, if one is loaded. */
    static ServerLevel levelOf(ChunkGenerator generator) {
        MinecraftServer server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null || generator == null) return null;
        for (ServerLevel level : server.getAllLevels()) {
            if (level.getChunkSource().getGenerator() == generator) return level;
        }
        return null;
    }

    static boolean oceanOrRiver(Holder<Biome> biome) {
        return biome.is(net.minecraft.tags.BiomeTags.IS_OCEAN) || biome.is(net.minecraft.tags.BiomeTags.IS_RIVER);
    }
}
