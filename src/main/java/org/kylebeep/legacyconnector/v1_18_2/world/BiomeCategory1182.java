package org.kylebeep.legacyconnector.v1_18_2.world;

import com.mojang.serialization.Codec;
import java.util.Arrays;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.common.Tags;

/**
 * Minecraft 1.18.2's {@code Biome.BiomeCategory} (1.19 replaced it with biome tags): the loader renames the enum to this one. A biome built in code has the
 * category its builder was given, one of the game's own the one it had in 1.18.2 ({@link #VANILLA}); both are known while mods load, before tags are.
 * Any other is read from its tags, the vanilla {@code minecraft:is_*} ones and the common {@code c:is_*} ones, in the order 1.18.2's own biomes would be sorted.
 */
public enum BiomeCategory1182 implements StringRepresentable {
    NONE("none"), TAIGA("taiga"), EXTREME_HILLS("extreme_hills"), JUNGLE("jungle"), MESA("mesa"), PLAINS("plains"), SAVANNA("savanna"), ICY("icy"),
    THEEND("the_end"), BEACH("beach"), FOREST("forest"), OCEAN("ocean"), DESERT("desert"), RIVER("river"), SWAMP("swamp"), MUSHROOM("mushroom"),
    NETHER("nether"), UNDERGROUND("underground"), MOUNTAIN("mountain");

    public static final Codec<BiomeCategory1182> CODEC = StringRepresentable.fromEnum(BiomeCategory1182::values);
    private static final Map<String, BiomeCategory1182> BY_NAME = Arrays.stream(values()).collect(Collectors.toMap(BiomeCategory1182::getName, Function.identity()));

    /** The category of each of the game's biomes, as the 1.18.2 game itself lists them (its data reports; 1.16.5 had the same ones for the ids both have). */
    private static final Map<String, BiomeCategory1182> VANILLA = new java.util.HashMap<>();

    static {
        vanilla(BEACH, "beach snowy_beach stony_shore");
        vanilla(DESERT, "desert");
        vanilla(EXTREME_HILLS, "windswept_forest windswept_gravelly_hills windswept_hills");
        vanilla(FOREST, "birch_forest dark_forest flower_forest forest grove old_growth_birch_forest");
        vanilla(ICY, "ice_spikes snowy_plains");
        vanilla(JUNGLE, "bamboo_jungle jungle sparse_jungle");
        vanilla(MESA, "badlands eroded_badlands wooded_badlands");
        vanilla(MOUNTAIN, "frozen_peaks jagged_peaks meadow snowy_slopes stony_peaks");
        vanilla(MUSHROOM, "mushroom_fields");
        vanilla(NETHER, "basalt_deltas crimson_forest nether_wastes soul_sand_valley warped_forest");
        vanilla(NONE, "the_void");
        vanilla(OCEAN, "cold_ocean deep_cold_ocean deep_frozen_ocean deep_lukewarm_ocean deep_ocean frozen_ocean lukewarm_ocean ocean warm_ocean");
        vanilla(PLAINS, "plains sunflower_plains");
        vanilla(RIVER, "frozen_river river");
        vanilla(SAVANNA, "savanna savanna_plateau windswept_savanna");
        vanilla(SWAMP, "swamp");
        vanilla(TAIGA, "old_growth_pine_taiga old_growth_spruce_taiga snowy_taiga taiga");
        vanilla(THEEND, "end_barrens end_highlands end_midlands small_end_islands the_end");
        vanilla(UNDERGROUND, "dripstone_caves lush_caves");
        // newer than 1.18.2: what their tags say today
        vanilla(SWAMP, "mangrove_swamp");
        vanilla(MOUNTAIN, "cherry_grove");
        vanilla(UNDERGROUND, "deep_dark");
    }

    private final String name;

    private static void vanilla(BiomeCategory1182 category, String biomes) {
        for (String biome : biomes.split(" ")) VANILLA.put(biome, category);
    }

    BiomeCategory1182(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    public static BiomeCategory1182 byName(String name) {
        return BY_NAME.get(name);
    }

    @Override
    public String getSerializedName() {
        return name;
    }

    /** The category of a biome: the one it was built with, vanilla's own, else from its tags (NONE for a biome no tag describes). */
    public static BiomeCategory1182 of(Holder<Biome> biome) {
        if (biome == null) return NONE;
        BiomeCategory1182 known = known(biome);
        return known != null ? known : ofTags(biome);
    }

    /** What is known of the biome without its tags, by its id or as the object its mod built; null for nothing. */
    private static BiomeCategory1182 known(Holder<Biome> biome) {
        net.minecraft.resources.ResourceLocation id = biome.unwrapKey().map(net.minecraft.resources.ResourceKey::location).orElse(null);
        if (id == null) {
            if (!biome.isBound()) return null;
            if (org.kylebeep.legacyconnector.v1_16_5.world.BiomeTerrain1165.categoryOf(biome.value()) instanceof BiomeCategory1182 built) return built;
            id = org.kylebeep.legacyconnector.v1_19_2.migrate.BuiltinRegistries1192.bootstrapName(net.minecraft.core.registries.Registries.BIOME, biome.value());
            if (id == null) return null;
        }
        if (org.kylebeep.legacyconnector.v1_16_5.world.BiomeTerrain1165.categoryOf(id) instanceof BiomeCategory1182 built) return built;
        return id.getNamespace().equals("minecraft") ? VANILLA.get(id.getPath()) : null;
    }

    private static BiomeCategory1182 ofTags(Holder<Biome> biome) {
        if (is(biome, BiomeTags.IS_NETHER, Tags.Biomes.IS_NETHER)) return NETHER;
        if (is(biome, BiomeTags.IS_END, Tags.Biomes.IS_END)) return THEEND;
        if (is(biome, Tags.Biomes.IS_UNDERGROUND, Tags.Biomes.IS_CAVE)) return UNDERGROUND;
        if (is(biome, Tags.Biomes.IS_MUSHROOM)) return MUSHROOM;
        if (is(biome, BiomeTags.IS_OCEAN, Tags.Biomes.IS_OCEAN)) return OCEAN;
        if (is(biome, BiomeTags.IS_RIVER, Tags.Biomes.IS_RIVER)) return RIVER;
        if (is(biome, BiomeTags.IS_BEACH, Tags.Biomes.IS_BEACH, Tags.Biomes.IS_STONY_SHORES)) return BEACH;
        if (is(biome, BiomeTags.IS_BADLANDS, Tags.Biomes.IS_BADLANDS)) return MESA;
        if (is(biome, BiomeTags.IS_JUNGLE, Tags.Biomes.IS_JUNGLE)) return JUNGLE;
        if (is(biome, BiomeTags.IS_SAVANNA, Tags.Biomes.IS_SAVANNA)) return SAVANNA;
        if (is(biome, Tags.Biomes.IS_SWAMP)) return SWAMP;
        if (is(biome, Tags.Biomes.IS_DESERT)) return DESERT;
        if (is(biome, Tags.Biomes.IS_MOUNTAIN_PEAK, Tags.Biomes.IS_MOUNTAIN_SLOPE)) return MOUNTAIN;
        if (is(biome, BiomeTags.IS_TAIGA, Tags.Biomes.IS_TAIGA)) return TAIGA;
        if (is(biome, Tags.Biomes.IS_WINDSWEPT, BiomeTags.IS_HILL, Tags.Biomes.IS_HILL)) return EXTREME_HILLS;
        if (is(biome, Tags.Biomes.IS_ICY, Tags.Biomes.IS_SNOWY_PLAINS)) return ICY;
        if (is(biome, BiomeTags.IS_FOREST, Tags.Biomes.IS_FOREST)) return FOREST;
        if (is(biome, BiomeTags.IS_MOUNTAIN, Tags.Biomes.IS_MOUNTAIN)) return MOUNTAIN;
        if (is(biome, Tags.Biomes.IS_PLAINS)) return PLAINS;
        return NONE;
    }

    /** Categories a mod set on a biome (1.18.2's field was writable: Architectury's biome modifications set it); weak, so a biome of a closed world goes. */
    private static final Map<Biome, BiomeCategory1182> SET = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    /** {@code biome.getBiomeCategory()} and a read of the {@code biomeCategory} field: the category a mod set, else {@link #of(Holder)}. */
    public static BiomeCategory1182 of(Biome biome) {
        if (biome != null && !SET.isEmpty()) {
            BiomeCategory1182 set = SET.get(biome);
            if (set != null) return set;
        }
        return of(Biomes1182.holder(biome));
    }

    /** A write of the {@code biomeCategory} field: later reads of the biome's category answer it (null: back to its tags). */
    public static void set(Biome biome, BiomeCategory1182 category) {
        if (biome == null) return;
        if (category == null) SET.remove(biome);
        else SET.put(biome, category);
    }

    @SafeVarargs
    private static boolean is(Holder<Biome> biome, TagKey<Biome>... tags) {
        for (TagKey<Biome> tag : tags) {
            if (biome.is(tag)) return true;
        }
        return false;
    }
}
