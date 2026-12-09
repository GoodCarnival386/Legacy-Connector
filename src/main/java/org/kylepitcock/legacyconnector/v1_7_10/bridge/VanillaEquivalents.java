package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import java.util.IdentityHashMap;
import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/**
 * Content that old mods added because 1.7.10 lacked it but modern vanilla has (Chisel's andesite, diorite and granite).
 * A mod block registered under one of these names stands for the vanilla block in its plain form (metadata 0): placing,
 * world generation, drops and recipe ingredients/results use the vanilla block and item, so recipes fuse with vanilla.
 * Its other metadata values (polished, bricks, ...) stay the mod's own.
 */
public final class VanillaEquivalents {
    private VanillaEquivalents() {}

    /** Block registry name (without domain) -> modern vanilla block id. */
    private static final Map<String, String> BY_NAME = Map.of(
            "andesite", "minecraft:andesite",
            "diorite", "minecraft:diorite",
            "granite", "minecraft:granite");

    /**
     * Copy on write: a few entries, written only as mods register blocks, read on every legacy block placement (world generation threads
     * too), so reads take no lock.
     */
    private static volatile Map<Block, net.minecraft.world.level.block.Block> blocks = Map.of();

    /** Called when a mod registers a block; {@code legacyName} is "domain:name". */
    static synchronized void consider(Block block, String legacyName) {
        int colon = legacyName.indexOf(':');
        if (colon < 0 || legacyName.startsWith("minecraft:")) return;
        String vanilla = BY_NAME.get(legacyName.substring(colon + 1).toLowerCase(java.util.Locale.ROOT));
        if (vanilla == null) return;
        var modern = org.kylepitcock.legacyconnector.core.host.HostRegistries.get(BuiltInRegistries.BLOCK, ResourceLocation.parse(vanilla));
        if (modern == null) return;
        Map<Block, net.minecraft.world.level.block.Block> next = new IdentityHashMap<>(blocks);
        next.put(block, modern);
        blocks = next;
    }

    /** The vanilla block a plain (metadata 0) mod block stands for, or null. */
    public static net.minecraft.world.level.block.Block block(Block block, int meta) {
        if (meta != 0) return null;
        Map<Block, net.minecraft.world.level.block.Block> now = blocks;
        return now.isEmpty() ? null : now.get(block);
    }

    public static Item item(Block block, int meta) {
        var modern = block(block, meta);
        return modern == null ? null : modern.asItem();
    }
}
