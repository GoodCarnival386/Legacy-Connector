package org.kylebeep.legacyconnector.core;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntFunction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Worlds of a build in which a mod's block under one of the game's names was a block of its own ({@code mod:torch[meta=1]}), because the game's could not
 * hold it, while here the game's block runs the mod's. What stands there becomes the game's block of the same metadata: in chunks before they are read, and
 * in the block states entities and structures keep. The name alone is an alias of the registry, so the world is not told that the block is gone.
 */
public final class SwappedNames {
    private static final Map<String, IntFunction<BlockState>> STATES = new ConcurrentHashMap<>();

    private SwappedNames() {}

    /** {@code old} was the mod's block; {@code states}: the game's state for a metadata. */
    public static void add(ResourceLocation old, IntFunction<BlockState> states) {
        if (BuiltInRegistries.BLOCK.containsKey(old)) return; // the mod has another block of that name
        STATES.put(old.toString(), states);
        MissingContent.alias(BuiltInRegistries.BLOCK, old, BuiltInRegistries.BLOCK.getKey(states.apply(0).getBlock()));
    }

    /** Undoes {@link #add} but for the alias (tests). */
    static void forget(ResourceLocation old) {
        STATES.remove(old.toString());
    }

    /** The game's state for a saved one of such a block, or null for any other. */
    public static BlockState now(CompoundTag saved) {
        if (STATES.isEmpty()) return null;
        String name = saved.getString("Name");
        var states = STATES.get(name);
        if (states == null || BuiltInRegistries.BLOCK.containsKey(ResourceLocation.parse(name))) return null;
        int meta = 0;
        try {
            meta = Integer.parseInt(saved.getCompound("Properties").getString("meta")) & 15;
        } catch (NumberFormatException e) {
            // saved without one: its first state
        }
        return states.apply(meta);
    }

    /** Changes a chunk's tag as it comes from the disk. */
    public static void chunk(CompoundTag tag) {
        if (STATES.isEmpty()) return;
        ListTag sections = tag.getList("sections", Tag.TAG_COMPOUND);
        for (int i = 0; i < sections.size(); i++) {
            ListTag palette = sections.getCompound(i).getCompound("block_states").getList("palette", Tag.TAG_COMPOUND);
            for (int k = 0; k < palette.size(); k++) {
                BlockState now = now(palette.getCompound(k));
                if (now == null) continue;
                palette.set(k, NbtUtils.writeBlockState(now));
                tag.putBoolean("shouldSave", true);
            }
        }
    }
}
