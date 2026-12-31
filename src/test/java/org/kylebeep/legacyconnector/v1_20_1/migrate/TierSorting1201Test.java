package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Supplier;
import legacyconnector.v1_20_1.net.minecraftforge.common.ForgeTier;
import legacyconnector.v1_20_1.net.minecraftforge.common.TierSortingRegistry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagEntry;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.block.Block;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Forge 1.20.1's order of tool tiers and the 1.21.1 tag of blocks a legacy tier cannot drop, which must follow that order. */
class TierSorting1201Test {
    private static final ForgeTier STEEL = tier(3, "testtiers:needs_steel_tool");
    private static final ForgeTier MITHRIL = tier(3, "testtiers:needs_mithril_tool");
    private static final ForgeTier STAR = tier(9, "testtiers:needs_star_tool");
    /** Outside the order. */
    private static final ForgeTier LOOSE_IRON = tier(2, "testtiers:needs_loose_tool");
    private static final ForgeTier LOOSE_HIGH = tier(7, "testtiers:needs_loose_tool");

    private static ForgeTier tier(int level, String tag) {
        return new ForgeTier(level, 1000, 8F, 3F, 10, TagKey.create(Registries.BLOCK, id(tag)), () -> null);
    }

    private static ResourceLocation id(String s) {
        return ResourceLocation.parse(s);
    }

    @BeforeAll
    static void register() {
        // the tools are made first, as some mods do: the order must still count
        for (Tier t : List.of(STAR, LOOSE_IRON, LOOSE_HIGH)) t.getIncorrectBlocksForDrops();
        // mithril names steel before steel is registered; star names a tier by text
        TierSortingRegistry.registerTier(MITHRIL, id("testtiers:mithril"), List.of(id("testtiers:steel")), List.of(Tiers.DIAMOND));
        TierSortingRegistry.registerTier(STEEL, id("testtiers:steel"), List.of(Tiers.IRON), List.of(id("diamond"), id("absent:tier")));
        TierSortingRegistry.registerTier(STAR, id("testtiers:star"), List.of("minecraft:netherite"), List.of());
    }

    @Test
    void theOrderFollowsTheNamedTiers() {
        List<Tier> order = TierSortingRegistry.getSortedTiers();
        List<Tier> expected = List.of(Tiers.WOOD, Tiers.GOLD, Tiers.STONE, Tiers.IRON, STEEL, MITHRIL, Tiers.DIAMOND, Tiers.NETHERITE, STAR);
        assertEquals(expected, order.stream().filter(expected::contains).toList());
        assertEquals(List.of(), TierSortingRegistry.getTiersLowerThan(LOOSE_IRON));
    }

    @Test
    void aTierNamedButNotRegisteredIsRefused() {
        assertThrows(NullPointerException.class, () -> TierSortingRegistry.registerTier(tier(1, "testtiers:x"), id("testtiers:x"), List.of(LOOSE_IRON), List.of()));
        assertThrows(IllegalStateException.class, () -> TierSortingRegistry.registerTier(tier(1, "testtiers:y"), id("testtiers:y"), List.of(5), List.of()));
        assertFalse(TierSortingRegistry.getSortedTiers().stream().anyMatch(t -> t instanceof ForgeTier f && f.getLevel() == 1));
    }

    /** What the tier's tag holds once the data packs are read, tags resolved down to blocks. */
    private static Set<String> refused(Tier tier) throws Exception {
        Map<ResourceLocation, List<TagLoader.EntryWithSource>> tags = new HashMap<>();
        put(tags, "minecraft:needs_stone_tool", "stone_block");
        put(tags, "minecraft:needs_iron_tool", "iron_block");
        put(tags, "minecraft:needs_diamond_tool", "diamond_block");
        put(tags, "neoforge:needs_netherite_tool", "netherite_block");
        put(tags, "testtiers:needs_steel_tool", "steel_block");
        put(tags, "testtiers:needs_mithril_tool", "mithril_block");
        put(tags, "testtiers:needs_star_tool", "star_block");
        put(tags, "testtiers:needs_loose_tool", "loose_block");
        put(tags, "minecraft:incorrect_for_netherite_tool");
        put(tags, "minecraft:incorrect_for_diamond_tool", "#neoforge:needs_netherite_tool");
        put(tags, "minecraft:incorrect_for_iron_tool", "#minecraft:needs_diamond_tool", "#neoforge:needs_netherite_tool");
        put(tags, "minecraft:incorrect_for_stone_tool", "#minecraft:needs_diamond_tool", "#minecraft:needs_iron_tool", "#neoforge:needs_netherite_tool");
        String wooden = "minecraft:incorrect_for_wooden_tool";
        put(tags, wooden, "#minecraft:needs_diamond_tool", "#minecraft:needs_iron_tool", "#minecraft:needs_stone_tool", "#neoforge:needs_netherite_tool");
        put(tags, "minecraft:incorrect_for_gold_tool", "#" + wooden);
        TagKey<Block> tag = tier.getIncorrectBlocksForDrops();
        try {
            Method fill = Class.forName("org.kylebeep.legacyconnector.v1_20_1.migrate.TierTags1201").getDeclaredMethod("fill", Map.class, Supplier.class);
            fill.setAccessible(true);
            fill.invoke(null, tags, (Supplier<Object>) ArrayList::new);
        } catch (ClassNotFoundException e) {
            // the layer adds nothing to the tags
        }
        assertEquals(tag, tier.getIncorrectBlocksForDrops());
        Set<String> out = new TreeSet<>();
        resolve(tags, tag.location(), out);
        return out;
    }

    private static void put(Map<ResourceLocation, List<TagLoader.EntryWithSource>> tags, String tag, String... entries) {
        List<TagLoader.EntryWithSource> list = new ArrayList<>();
        for (String e : entries) {
            list.add(new TagLoader.EntryWithSource(e.startsWith("#") ? TagEntry.tag(id(e.substring(1))) : TagEntry.element(id("testtiers:" + e)), "test"));
        }
        tags.put(id(tag), list);
    }

    private static void resolve(Map<ResourceLocation, List<TagLoader.EntryWithSource>> tags, ResourceLocation tag, Set<String> out) {
        for (TagLoader.EntryWithSource e : tags.getOrDefault(tag, List.of())) {
            if (e.entry().isTag()) resolve(tags, e.entry().getId(), out);
            else out.add(e.entry().getId().getPath());
        }
    }

    @Test
    void aSortedTierRefusesTheTagsOfAllLaterTiers() throws Exception {
        assertEquals(Set.of("mithril_block", "diamond_block", "netherite_block", "star_block"), refused(STEEL));
        assertEquals(Set.of("diamond_block", "netherite_block", "star_block"), refused(MITHRIL));
        assertEquals(Set.of(), refused(STAR));
        assertNotEquals(STEEL.getIncorrectBlocksForDrops(), MITHRIL.getIncorrectBlocksForDrops());
    }

    @Test
    void theGamesTiersRefuseTheBlocksOfLaterLegacyTiers() throws Exception {
        assertEquals(Set.of("steel_block", "mithril_block", "diamond_block", "netherite_block", "star_block"), refused(Tiers.IRON));
        assertEquals(Set.of("netherite_block", "star_block"), refused(Tiers.DIAMOND));
        assertEquals(Set.of("star_block"), refused(Tiers.NETHERITE));
    }

    @Test
    void aTierOutsideTheOrderGoesByItsLevel() throws Exception {
        assertEquals(Set.of("diamond_block"), refused(LOOSE_IRON));
        assertEquals(Set.of(), refused(LOOSE_HIGH));
    }

    /** A mod's own class, after the loader gave it the bridge to {@code getLevel()}. */
    private record OwnTier(int getLevel) implements Tier {
        @Override public int getUses() { return 1; }
        @Override public float getSpeed() { return 1; }
        @Override public float getAttackDamageBonus() { return 1; }
        @Override public TagKey<Block> getIncorrectBlocksForDrops() { return BlockTags.INCORRECT_FOR_IRON_TOOL; }
        @Override public int getEnchantmentValue() { return 1; }
        @Override public net.minecraft.world.item.crafting.Ingredient getRepairIngredient() { return null; }
    }

    @Test
    void theLevelIsTheOneTheTierSays() {
        assertEquals(9, EntityCompat.tierLevel(STAR));
        assertEquals(6, EntityCompat.tierLevel(new OwnTier(6)));
        assertEquals(3, EntityCompat.tierLevel(Tiers.DIAMOND));
        assertTrue(STAR.toString().startsWith("ForgeTier[level=9, uses=1000"));
    }
}
