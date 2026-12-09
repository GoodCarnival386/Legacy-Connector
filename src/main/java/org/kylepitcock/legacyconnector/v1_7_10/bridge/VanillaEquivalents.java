package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import java.util.IdentityHashMap;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/**
 * Content that old mods added because 1.7.10 lacked it but modern vanilla has (the 1.8 stones of Chisel, Botania and Gany's Surface).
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
}
