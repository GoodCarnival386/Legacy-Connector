package org.kylebeep.legacyconnector.v1_16_5.world;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.world.level.levelgen.VerticalAnchor;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import org.kylebeep.legacyconnector.core.worldgen.SeededChunkGenerator;

/**
 * 1.16 biomes in the overworld lay their own surface, as in 1.16, when TerraBlender is not installed (with it: {@code LegacySurfaceRules}). In the
 * columns of 1.16 biomes that brought a surface builder, {@link LegacySurfaceRule1165} runs after the bedrock floor; every other column goes straight to
 * the overworld's own rules.
 * <p>In the game's nether and end they do so with and without TerraBlender ({@link #joinOther}): 1.16 laid a column with the one builder of the biome at
 * its top, and TerraBlender asks the rules of each block's biome.
 */
public final class OverworldSurface1165 {
    /** The overworld's settings, their own rule, and that rule with the 1.16 surfaces in front. */
    private record Joined(NoiseGeneratorSettings settings, SurfaceRules.RuleSource own, SurfaceRules.RuleSource rule) {}

    private static volatile NoiseGeneratorSettings overworld;
    private static volatile Joined joined;

    /** The settings of the nether or the end, the rule of the 1.16 builders there, and the last rule asked for with it in front. */
    private static final class Other {
        final NoiseGeneratorSettings settings;
        final SurfaceRules.RuleSource builders;
        volatile Joined joined;

        Other(NoiseGeneratorSettings settings, SurfaceRules.RuleSource builders) {
            this.settings = settings;
            this.builders = builders;
        }
    }

    private static volatile List<Other> others = List.of();

    private OverworldSurface1165() {}

    /** From common setup, once. {@code inOverworld}: also in the overworld (no TerraBlender). */
    public static void enable(boolean inOverworld) {
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent e) -> bind(e.getServer(), inOverworld));
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> clear());
    }

    private static void clear() {
        overworld = null;
        joined = null;
        others = List.of();
    }

    private static void bind(MinecraftServer server, boolean inOverworld) {
        clear();
        if (!BiomeTerrain1165.hasSurfaces()) return;
        List<Other> found = new ArrayList<>();
        for (var stem : server.registryAccess().registryOrThrow(Registries.LEVEL_STEM)) {
            boolean nether = stem.type().is(BuiltinDimensionTypes.NETHER);
            boolean end = stem.type().is(BuiltinDimensionTypes.END);
            if (!nether && !end && !stem.type().is(BuiltinDimensionTypes.OVERWORLD)) continue;
            NoiseGeneratorSettings settings = settingsOf(stem.generator(), server.registryAccess().lookupOrThrow(Registries.NOISE_SETTINGS),
                    nether ? NoiseGeneratorSettings.NETHER : end ? NoiseGeneratorSettings.END : NoiseGeneratorSettings.OVERWORLD);
            if (settings == null) continue;
            if (!nether && !end) {
                if (inOverworld && overworld == null) overworld = settings;
            } else if (found.stream().noneMatch(o -> o.settings == settings)) {
                found.add(new Other(settings, buildersOf(settings, nether)));
            }
        }
        others = List.copyOf(found);
        if (!found.isEmpty()) org.slf4j.LoggerFactory.getLogger("LegacyConnector/1.16.5").info(
                "1.16 biomes' own surface builders lay the ground of the nether and the end too: {}", String.join(", ", namespaces()));
    }

    /**
     * The noise settings {@code generator} makes its surface from, or null. A generator a legacy mod made in code (BYG's nether and end, a world type) is
     * built from the world seed later than this and is no noise generator itself: 1.16 handed such a mod the game's settings of the dimension.
     */
    static NoiseGeneratorSettings settingsOf(ChunkGenerator generator, HolderGetter<NoiseGeneratorSettings> registered, ResourceKey<NoiseGeneratorSettings> games) {
        if (generator instanceof NoiseBasedChunkGenerator noise) return noise.generatorSettings().value();
        return generator instanceof SeededChunkGenerator ? registered.get(games).map(Holder::value).orElse(null) : null;
    }

    /**
     * The 1.16 builders in the nether or the end, over the blocks and the sea level of its settings. 1.16's settings had simplex surface noise in the
     * end and Perlin noise in the nether, and bedrock at the nether's floor and roof only. No biome condition in front: the first block asked for in a
     * column is its top, and the rule keeps that biome's answer for the whole column.
     */
    static LegacySurfaceRule1165 buildersOf(NoiseGeneratorSettings settings, boolean nether) {
        int floor = settings.noiseSettings().minY();
        return new LegacySurfaceRule1165(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), settings.defaultBlock(),
                settings.defaultFluid(), settings.seaLevel(), !nether, false, Optional.empty(), !nether ? Optional.empty()
                        : Optional.of(new LegacySurfaceRule1165.Bedrock(Optional.of(floor), Optional.of(floor + settings.noiseSettings().height() - 1))));
    }

    /** The surface rule the game's generator uses: {@code own} (TerraBlender's, where installed), with the 1.16 surfaces in front in the nether and end. */
    public static SurfaceRules.RuleSource joinOther(NoiseGeneratorSettings settings, SurfaceRules.RuleSource own) {
        for (Other o : others) {
            if (o.settings != settings) continue;
            Joined j = o.joined;
            if (j == null || j.own != own) o.joined = j = new Joined(settings, own, SurfaceRules.sequence(o.builders, own));
            return j.rule;
        }
        return own;
    }

    /** The surface rule of {@code settings}: {@code own}, with the 1.16 surfaces in front when these are the overworld's settings. */
    public static SurfaceRules.RuleSource join(NoiseGeneratorSettings settings, SurfaceRules.RuleSource own) {
        if (settings != overworld) return own;
        Joined j = joined;
        if (j == null || j.settings != settings || j.own != own) joined = j = new Joined(settings, own, SurfaceRules.sequence(legacySurfaces(), own));
        return j.rule;
    }

    @SuppressWarnings("unchecked")
    private static SurfaceRules.RuleSource legacySurfaces() {
        ResourceKey<Biome>[] biomes = BiomeTerrain1165.surfaceIds().stream()
                .map(id -> ResourceKey.create(Registries.BIOME, ResourceLocation.parse(id))).toArray(ResourceKey[]::new);
        return SurfaceRules.ifTrue(SurfaceRules.isBiome(biomes), rule());
    }

    /** The 1.16 biomes' own builders in 1.21.1's overworld (stone, water, sea level 63). */
    public static LegacySurfaceRule1165 builders() {
        return new LegacySurfaceRule1165(Optional.empty(), Optional.empty(), Optional.empty(), Optional.empty(), Blocks.STONE.defaultBlockState(),
                Blocks.WATER.defaultBlockState(), 63, true, true, Optional.empty(), Optional.empty());
    }

    /** The namespaces of the 1.16 biomes that brought a surface builder (TerraBlender picks a biome's surface rule by its namespace). */
    public static java.util.Set<String> namespaces() {
        java.util.Set<String> out = new java.util.TreeSet<>();
        for (String id : BiomeTerrain1165.surfaceIds()) out.add(ResourceLocation.parse(id).getNamespace());
        return out;
    }

    /** Bedrock, then the 1.16 builders ({@link LegacySurfaceRule1165} for the overworld); null in a column no 1.16 builder laid. */
    public static SurfaceRules.RuleSource rule() {
        // vanilla's own bedrock rule: the builder answers for the whole column, bedrock would be missing under it
        SurfaceRules.RuleSource bedrock = SurfaceRules.ifTrue(
                SurfaceRules.verticalGradient("bedrock_floor", VerticalAnchor.bottom(), VerticalAnchor.aboveBottom(5)),
                SurfaceRules.state(Blocks.BEDROCK.defaultBlockState()));
        return SurfaceRules.sequence(bedrock, builders());
    }
}
