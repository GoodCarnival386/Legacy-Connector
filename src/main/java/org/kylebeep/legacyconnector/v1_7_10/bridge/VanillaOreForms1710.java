package org.kylebeep.legacyconnector.v1_7_10.bridge;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraftforge.oredict.OreDictionary;

/**
 * Which of the game's recipes stood in 1.7.10's list as ore recipes. {@code OreDictionary.initVanillaEntries} walked the list once: a shaped or shapeless
 * recipe with an ingredient of its replacement table (the same item and the very metadata of the table), whose output is none of its exclusions, was
 * taken out, and an ore recipe made of it was put at the end. Both tables are read from its code.
 */
final class VanillaOreForms1710 {
    private static final int ANY = OreDictionary.WILDCARD_VALUE;
    private static final String[] DYES = {"Black", "Red", "Green", "Brown", "Blue", "Purple", "Cyan", "LightGray", "Gray", "Pink", "Lime", "Yellow", "LightBlue",
            "Magenta", "Orange", "White"};

    private static final class Tables {
        static final Map<Item, Map<Integer, String>> REPLACEMENTS = new IdentityHashMap<>();
        static final List<ItemStack> EXCLUSIONS = List.of(new ItemStack(Blocks.lapis_block), new ItemStack(Items.cookie), new ItemStack(Blocks.stonebrick),
                new ItemStack(Blocks.stone_slab, 1, ANY), new ItemStack(Blocks.stone_stairs), new ItemStack(Blocks.cobblestone_wall),
                new ItemStack(Blocks.oak_stairs), new ItemStack(Blocks.spruce_stairs), new ItemStack(Blocks.birch_stairs), new ItemStack(Blocks.jungle_stairs),
                new ItemStack(Blocks.acacia_stairs), new ItemStack(Blocks.dark_oak_stairs), new ItemStack(Blocks.glass_pane));

        static {
            put(new ItemStack(Items.stick), "stickWood");
            put(new ItemStack(Blocks.planks), "plankWood");
            put(new ItemStack(Blocks.planks, 1, ANY), "plankWood");
            put(new ItemStack(Blocks.stone), "stone");
            put(new ItemStack(Blocks.stone, 1, ANY), "stone");
            put(new ItemStack(Blocks.cobblestone), "cobblestone");
            put(new ItemStack(Blocks.cobblestone, 1, ANY), "cobblestone");
            put(new ItemStack(Items.gold_ingot), "ingotGold");
            put(new ItemStack(Items.iron_ingot), "ingotIron");
            put(new ItemStack(Items.diamond), "gemDiamond");
            put(new ItemStack(Items.emerald), "gemEmerald");
            put(new ItemStack(Items.redstone), "dustRedstone");
            put(new ItemStack(Items.glowstone_dust), "dustGlowstone");
            put(new ItemStack(Blocks.glowstone), "glowstone");
            put(new ItemStack(Items.slime_ball), "slimeball");
            put(new ItemStack(Blocks.glass), "blockGlassColorless");
            for (int i = 0; i < DYES.length; i++) {
                put(new ItemStack(Items.dye, 1, i), "dye" + DYES[i]);
                put(new ItemStack(Blocks.stained_glass, 1, 15 - i), "blockGlass" + DYES[i]);
                put(new ItemStack(Blocks.stained_glass_pane, 1, 15 - i), "paneGlass" + DYES[i]);
            }
        }

        private static void put(ItemStack stack, String name) {
            if (stack.getItem() != null) REPLACEMENTS.computeIfAbsent(stack.getItem(), k -> new HashMap<>()).put(stack.getItemDamage(), name);
        }
    }

    private VanillaOreForms1710() {}

    /**
     * For each of a recipe's stacks (null for an empty cell) the ore name Forge put in its place, or null where the stack stayed; null as a whole for a
     * recipe Forge left alone. An exclusion's any-metadata (the stone slabs') did not count: Forge asked with the output first, so their recipes were replaced too.
     */
    static String[] of(ItemStack output, List<ItemStack> cells, boolean shaped) {
        for (ItemStack excluded : Tables.EXCLUSIONS) if (OreDictionary.itemMatches(output, excluded, false)) return null;
        boolean replaced = false;
        for (ItemStack cell : cells) replaced |= name(cell, true) != null;
        if (!replaced) return null;
        String[] names = new String[cells.size()];
        // Forge compared the metadata strictly for a shaped recipe's cells and loosely for a shapeless one's
        for (int i = 0; i < names.length; i++) names[i] = name(cells.get(i), shaped);
        return names;
    }

    private static String name(ItemStack cell, boolean strict) {
        if (cell == null || cell.getItem() == null) return null;
        Map<Integer, String> names = Tables.REPLACEMENTS.get(cell.getItem());
        if (names == null) return null;
        String exact = names.get(cell.getItemDamage());
        return exact != null || strict ? exact : names.get(ANY);
    }
}
