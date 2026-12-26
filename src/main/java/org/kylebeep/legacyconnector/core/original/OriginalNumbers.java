package org.kylebeep.legacyconnector.core.original;

import java.util.Map;
import net.minecraft.nbt.CompoundTag;

/**
 * A 1.7.10 mod's own data names blocks and items by number (inventories in its tile entities, a short array of ids, an id in an int). The numbers of
 * old blocks and items are kept per world anyway ({@code core.numbers}), so an original world starts with the numbers the original game gave: the mod's
 * data then reads as it was written, without anyone knowing its format.
 */
public final class OriginalNumbers {
    private OriginalNumbers() {}

    /** The saved tables an original world starts with, in the form {@code SavedNumbers} keeps; empty for every other world. */
    public static CompoundTag saved() {
        CompoundTag out = new CompoundTag();
        OriginalIds ids = OriginalIds.current();
        if (ids == null || !ids.numbered()) return out; // from 1.8.9 on stacks are saved by name
        CompoundTag version = new CompoundTag();
        version.put("block", table(ids.blocks(), true));
        version.put("item", table(ids.items(), false));
        out.put("1.7.10", version);
        return out;
    }

    private static CompoundTag table(Map<Integer, String> names, boolean block) {
        CompoundTag numbers = new CompoundTag();
        names.forEach((number, name) -> {
            if (!OriginalIds.ofMod(name)) return;
            String current = name;
            for (OriginalLane lane : OriginalChunks.lanes.get()) {
                current = lane.currentName(block, name);
                if (!current.equals(name)) break;
            }
            numbers.putInt(current, number);
        });
        CompoundTag out = new CompoundTag();
        out.put("numbers", numbers);
        return out;
    }
}
