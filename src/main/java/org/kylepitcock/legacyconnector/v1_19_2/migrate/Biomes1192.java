package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderOwner;
import net.minecraft.core.HolderSet;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.worldgen.biome.EndBiomes;
import net.minecraft.data.worldgen.biome.NetherBiomes;
import net.minecraft.data.worldgen.biome.OverworldBiomes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.sounds.Music;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.BiomeGenerationSettings;
import net.minecraft.world.level.biome.MobSpawnSettings;
import net.minecraft.world.level.levelgen.carver.ConfiguredWorldCarver;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * 1.19.2's vanilla biome builders ({@code OverworldBiomes.jungle()}, {@code NetherBiomes.crimsonForest()}, ...) read the built-in feature registries;
 * 1.19.3 made those registries data and the builders take the placed feature and carver lookups. Mods used them as biome placeholders
 * ({@code BIOMES.register("x", OverworldBiomes::theVoid)}, the real biome coming from their data) or as a base for their own. The lookups are the loaded
 * world's; before a world exists, references by key, which name the feature the way the biome's data names it.
 * Rows: {@code forward/1.19.2/mc-calls.tsv}, generated from both versions' builders.
 */
public final class Biomes1192 {
    private Biomes1192() {}

    private static final HolderOwner<Object> UNBOUND = new HolderOwner<>() {};

    static HolderGetter<PlacedFeature> placed() {
        return lookup(Registries.PLACED_FEATURE);
    }

    static HolderGetter<ConfiguredWorldCarver<?>> carvers() {
        return lookup(Registries.CONFIGURED_CARVER);
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static <T> HolderGetter<T> lookup(ResourceKey<? extends Registry<? extends T>> key) {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) {
            Optional<? extends HolderGetter<T>> world = (Optional) server.registryAccess().lookup((ResourceKey) key);
            if (world.isPresent()) return world.get();
        }
        HolderOwner<T> owner = (HolderOwner) UNBOUND;
        return new HolderGetter<>() {
            @Override
            public Optional<Holder.Reference<T>> get(ResourceKey<T> id) {
                return Optional.of(Holder.Reference.createStandAlone(owner, id));
            }

            @Override
            public Optional<HolderSet.Named<T>> get(TagKey<T> tag) {
                return Optional.of(HolderSet.emptyNamed(owner, tag));
            }
        };
    }

    /** {@code OverworldBiomes.meadow()}: 1.20 made it {@code meadowOrCherryGrove(..., false)}. */
    public static Biome overworldMeadow() {
        return OverworldBiomes.meadowOrCherryGrove(placed(), carvers(), false);
    }

    public static Biome overworldOldGrowthTaiga(boolean isSpruce) {
        return OverworldBiomes.oldGrowthTaiga(placed(), carvers(), isSpruce);
    }

    public static Biome overworldSparseJungle() {
        return OverworldBiomes.sparseJungle(placed(), carvers());
    }

    public static Biome overworldJungle() {
        return OverworldBiomes.jungle(placed(), carvers());
    }

    public static Biome overworldBambooJungle() {
        return OverworldBiomes.bambooJungle(placed(), carvers());
    }

    public static Biome overworldWindsweptHills(boolean isForest) {
        return OverworldBiomes.windsweptHills(placed(), carvers(), isForest);
    }

    public static Biome overworldDesert() {
        return OverworldBiomes.desert(placed(), carvers());
    }

    public static Biome overworldPlains(boolean isSunflowerPlains, boolean isCold, boolean isIceSpikes) {
        return OverworldBiomes.plains(placed(), carvers(), isSunflowerPlains, isCold, isIceSpikes);
    }

    public static Biome overworldMushroomFields() {
        return OverworldBiomes.mushroomFields(placed(), carvers());
    }

    public static Biome overworldSavanna(boolean isShatteredSavanna, boolean isPlateau) {
        return OverworldBiomes.savanna(placed(), carvers(), isShatteredSavanna, isPlateau);
    }

    public static Biome overworldBadlands(boolean trees) {
        return OverworldBiomes.badlands(placed(), carvers(), trees);
    }

    public static Biome overworldColdOcean(boolean isDeep) {
        return OverworldBiomes.coldOcean(placed(), carvers(), isDeep);
    }

    public static Biome overworldOcean(boolean isDeep) {
        return OverworldBiomes.ocean(placed(), carvers(), isDeep);
    }

    public static Biome overworldLukeWarmOcean(boolean isDeep) {
        return OverworldBiomes.lukeWarmOcean(placed(), carvers(), isDeep);
    }

    public static Biome overworldWarmOcean() {
        return OverworldBiomes.warmOcean(placed(), carvers());
    }

    public static Biome overworldFrozenOcean(boolean isDeep) {
        return OverworldBiomes.frozenOcean(placed(), carvers(), isDeep);
    }

    public static Biome overworldForest(boolean isBirchForest, boolean tallBirchTrees, boolean isFlowerForest) {
        return OverworldBiomes.forest(placed(), carvers(), isBirchForest, tallBirchTrees, isFlowerForest);
    }

    public static Biome overworldTaiga(boolean isCold) {
        return OverworldBiomes.taiga(placed(), carvers(), isCold);
    }

    public static Biome overworldDarkForest() {
        return OverworldBiomes.darkForest(placed(), carvers());
    }

    public static Biome overworldSwamp() {
        return OverworldBiomes.swamp(placed(), carvers());
    }

    public static Biome overworldMangroveSwamp() {
        return OverworldBiomes.mangroveSwamp(placed(), carvers());
    }

    public static Biome overworldRiver(boolean isCold) {
        return OverworldBiomes.river(placed(), carvers(), isCold);
    }

    public static Biome overworldBeach(boolean isCold, boolean isStony) {
        return OverworldBiomes.beach(placed(), carvers(), isCold, isStony);
    }

    public static Biome overworldTheVoid() {
        return OverworldBiomes.theVoid(placed(), carvers());
    }

    public static Biome overworldFrozenPeaks() {
        return OverworldBiomes.frozenPeaks(placed(), carvers());
    }

    public static Biome overworldJaggedPeaks() {
        return OverworldBiomes.jaggedPeaks(placed(), carvers());
    }

    public static Biome overworldStonyPeaks() {
        return OverworldBiomes.stonyPeaks(placed(), carvers());
    }

    public static Biome overworldSnowySlopes() {
        return OverworldBiomes.snowySlopes(placed(), carvers());
    }

    public static Biome overworldGrove() {
        return OverworldBiomes.grove(placed(), carvers());
    }

    public static Biome overworldLushCaves() {
        return OverworldBiomes.lushCaves(placed(), carvers());
    }

    public static Biome overworldDripstoneCaves() {
        return OverworldBiomes.dripstoneCaves(placed(), carvers());
    }

    public static Biome overworldDeepDark() {
        return OverworldBiomes.deepDark(placed(), carvers());
    }

    public static Biome netherNetherWastes() {
        return NetherBiomes.netherWastes(placed(), carvers());
    }

    public static Biome netherSoulSandValley() {
        return NetherBiomes.soulSandValley(placed(), carvers());
    }

    public static Biome netherBasaltDeltas() {
        return NetherBiomes.basaltDeltas(placed(), carvers());
    }

    public static Biome netherCrimsonForest() {
        return NetherBiomes.crimsonForest(placed(), carvers());
    }

    public static Biome netherWarpedForest() {
        return NetherBiomes.warpedForest(placed(), carvers());
    }

    public static Biome endEndBarrens() {
        return EndBiomes.endBarrens(placed(), carvers());
    }

    public static Biome endTheEnd() {
        return EndBiomes.theEnd(placed(), carvers());
    }

    public static Biome endEndMidlands() {
        return EndBiomes.endMidlands(placed(), carvers());
    }

    public static Biome endEndHighlands() {
        return EndBiomes.endHighlands(placed(), carvers());
    }

    public static Biome endSmallEndIslands() {
        return EndBiomes.smallEndIslands(placed(), carvers());
    }
}
