package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import java.util.IdentityHashMap;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/**
 * Content that old mods added because 1.7.10 lacked it but modern vanilla has (the 1.8 stones of Chisel, Botania and Gany's Surface; mods'
 * own mutton, rabbit and beetroot foods, see {@link #considerItem}).
 * A mod block that is one of them stands for the vanilla block: placing, world generation, drops and recipe ingredients/results use the
 * vanilla block and item, so the mod's recipes take and give vanilla stone (its own bricks and chiseled forms are crafted from vanilla
 * andesite) and the world holds one kind of each stone. Its other metadata values (bricks, chiseled, basalt, ...) stay the mod's own.
 * <p>
 * A block is recognized two ways: by the registry name of a block that is only that stone (Chisel's {@code andesite}, metadata 0), and by
 * the ore dictionary name a mod gives one metadata value ({@code stoneAndesite}, {@code stoneGranitePolished}, ...), the shared name every
 * 1.8-stone mod used.
 */
public final class VanillaEquivalents {
    private VanillaEquivalents() {}

    /** Block registry name (without domain) -> modern vanilla block id; the block's metadata 0. */
    private static final Map<String, String> BY_NAME = Map.of(
            "andesite", "minecraft:andesite",
            "diorite", "minecraft:diorite",
            "granite", "minecraft:granite");

    /** Ore dictionary name of one block metadata value -> modern vanilla block id. */
    private static final Map<String, String> BY_ORE = Map.of(
            "stoneAndesite", "minecraft:andesite",
            "stoneDiorite", "minecraft:diorite",
            "stoneGranite", "minecraft:granite",
            "stoneAndesitePolished", "minecraft:polished_andesite",
            "stoneDioritePolished", "minecraft:polished_diorite",
            "stoneGranitePolished", "minecraft:polished_granite");

    /**
     * Copy on write: a few entries, written only as mods register blocks and ore names, read on every legacy block placement (world
     * generation threads too), so reads take no lock. Indexed by metadata (0-15).
     */
    private static volatile Map<Block, net.minecraft.world.level.block.Block[]> blocks = Map.of();

    /** Called when a mod registers a block; {@code legacyName} is "domain:name". */
    static synchronized void consider(Block block, String legacyName) {
        int colon = legacyName.indexOf(':');
        if (colon < 0 || legacyName.startsWith("minecraft:")) return;
        put(block, 0, BY_NAME.get(legacyName.substring(colon + 1).toLowerCase(java.util.Locale.ROOT)));
    }

    /** Stone names a block registered so far, by metadata, until it has two (then it is a 1.8-stone block and all of them apply). */
    private static final Map<Block, Map<Integer, String>> CANDIDATES = new IdentityHashMap<>();

    /**
     * Called when a mod registers an ore dictionary name for one metadata value of its block (a wildcard registration is not one stone).
     * Only a block that back-ports the 1.8 stone set (two or more of these names on its metadata values: Botania's and Gany's Surface's
     * stone blocks) stands for vanilla: a rock block that only calls itself granite (GeoStrata's granite family, its own look and hardness)
     * stays its own.
     */
    public static synchronized void considerOre(String oreName, Block block, int meta) {
        if (block == null || meta < 0 || meta > 15 || block.mcc$vanilla != null || !BY_ORE.containsKey(oreName)) return;
        Map<Integer, String> names = CANDIDATES.computeIfAbsent(block, k -> new java.util.TreeMap<>());
        names.putIfAbsent(meta, oreName);
        if (new java.util.HashSet<>(names.values()).size() < 2) return;
        for (var e : names.entrySet()) put(block, e.getKey(), BY_ORE.get(e.getValue()));
    }

    private static void put(Block block, int meta, String vanilla) {
        if (vanilla == null) return;
        var modern = org.kylepitcock.legacyconnector.core.host.HostRegistries.get(BuiltInRegistries.BLOCK, ResourceLocation.parse(vanilla));
        if (modern == null) return;
        Map<Block, net.minecraft.world.level.block.Block[]> next = new IdentityHashMap<>(blocks);
        var byMeta = next.get(block);
        byMeta = byMeta == null ? new net.minecraft.world.level.block.Block[16] : byMeta.clone();
        if (byMeta[meta] != null) return; // the first name wins (a block registered under two stone names)
        byMeta[meta] = modern;
        next.put(block, byMeta);
        blocks = next;
    }

    /** The vanilla block a mod block with this metadata stands for, or null. */
    public static net.minecraft.world.level.block.Block block(Block block, int meta) {
        if (meta < 0 || meta > 15) return null;
        Map<Block, net.minecraft.world.level.block.Block[]> now = blocks;
        if (now.isEmpty()) return null;
        var byMeta = now.get(block);
        return byMeta == null ? null : byMeta[meta];
    }

    public static Item item(Block block, int meta) {
        var modern = block(block, meta);
        return modern == null ? null : modern.asItem();
    }

    // ---- items: foods 1.7.10 lacked that mods added themselves (mutton, rabbit, beetroot) ----

    /**
     * Item registry name (without domain and a leading "item.", lower case, underscores dropped) -> modern vanilla item. Only food items
     * without subtypes or damage count: a mod's mutton is the vanilla mutton, so every vanilla use (smoker and campfire recipes, wolves,
     * other mods' recipes and tags) takes it, and the world holds one kind of mutton.
     */
    private static final Map<String, String> ITEM_BY_NAME = Map.ofEntries(
            Map.entry("mutton", "minecraft:mutton"), Map.entry("muttonraw", "minecraft:mutton"), Map.entry("rawmutton", "minecraft:mutton"),
            Map.entry("muttoncooked", "minecraft:cooked_mutton"), Map.entry("cookedmutton", "minecraft:cooked_mutton"),
            Map.entry("rabbitraw", "minecraft:rabbit"), Map.entry("rawrabbit", "minecraft:rabbit"),
            Map.entry("rabbitcooked", "minecraft:cooked_rabbit"), Map.entry("cookedrabbit", "minecraft:cooked_rabbit"),
            Map.entry("rabbitstew", "minecraft:rabbit_stew"),
            Map.entry("beetroot", "minecraft:beetroot"), Map.entry("beetrootsoup", "minecraft:beetroot_soup"));

    /** Copy on write like {@link #blocks}: legacy item -> vanilla item, and vanilla item -> the first legacy item standing for it. */
    private static volatile Map<legacyconnector.v1_7_10.net.minecraft.item.Item, Item> items = Map.of();
    private static volatile Map<Item, legacyconnector.v1_7_10.net.minecraft.item.Item> legacyItems = Map.of();

    /** Called when a mod registers an item under {@code name}; true when it now stands for a vanilla item. */
    static synchronized boolean considerItem(legacyconnector.v1_7_10.net.minecraft.item.Item item, String name) {
        if (item == null || name == null || item.mcc$vanilla != null || items.containsKey(item)) return false;
        if (!(item instanceof legacyconnector.v1_7_10.net.minecraft.item.ItemFood) || item.getHasSubtypes() || item.isDamageable()) return false;
        String key = name.toLowerCase(java.util.Locale.ROOT);
        int colon = key.indexOf(':');
        if (colon >= 0) key = key.substring(colon + 1);
        if (key.startsWith("item.")) key = key.substring("item.".length());
        key = key.replace("_", "");
        String vanilla = ITEM_BY_NAME.get(key);
        if (vanilla == null) return false;
        var modern = org.kylepitcock.legacyconnector.core.host.HostRegistries.get(BuiltInRegistries.ITEM, ResourceLocation.parse(vanilla));
        if (modern == null || modern == net.minecraft.world.item.Items.AIR) return false;
        Map<legacyconnector.v1_7_10.net.minecraft.item.Item, Item> next = new IdentityHashMap<>(items);
        next.put(item, modern);
        items = next;
        if (!legacyItems.containsKey(modern)) {
            Map<Item, legacyconnector.v1_7_10.net.minecraft.item.Item> back = new IdentityHashMap<>(legacyItems);
            back.put(modern, item);
            legacyItems = back;
        }
        return true;
    }

    /** The vanilla item a mod item stands for, or null. */
    public static Item item(legacyconnector.v1_7_10.net.minecraft.item.Item item) {
        Map<legacyconnector.v1_7_10.net.minecraft.item.Item, Item> now = items;
        return now.isEmpty() ? null : now.get(item);
    }

    /** The mod item legacy code sees for a vanilla item one stands for (the first registered), or null. */
    public static legacyconnector.v1_7_10.net.minecraft.item.Item legacyItem(Item modern) {
        Map<Item, legacyconnector.v1_7_10.net.minecraft.item.Item> now = legacyItems;
        return now.isEmpty() ? null : now.get(modern);
    }
}
