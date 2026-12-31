package org.kylebeep.legacyconnector.core;

import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;

/**
 * A saved player as a mod reads the file: its items have the {@code Count}, {@code Damage} and {@code tag} of the mod's version beside what the present game
 * wrote. The file keeps the present form: written back, an entry the mod left alone is the present one again and one it changed or added is converted.
 */
public final class OldPlayerTags {
    /** In the player: the tag was handed out by {@link #give}. In an entry: the old keys as they were handed out, and the present item's id. */
    private static final String GIVEN = "LegacyConnectorGiven", ID = "LegacyConnectorId";
    private static final String[] LISTS = {"Inventory", "EnderItems"};

    private OldPlayerTags() {}

    /** How one version reads and writes an entry; {@code old} may answer null for an item the version cannot name. */
    public record Shape(Function<CompoundTag, CompoundTag> old, Function<CompoundTag, ItemStack> stack, Supplier<HolderLookup.Provider> registries) {}

    private static boolean player(CompoundTag tag) {
        return tag.contains("DataVersion", Tag.TAG_ANY_NUMERIC) && tag.contains("playerGameType") && tag.contains("Inventory", Tag.TAG_LIST);
    }

    /** The tag for the mod: the same one when it is no saved player, else a copy. */
    public static CompoundTag give(CompoundTag tag, Shape shape) {
        if (tag == null || !player(tag) || tag.contains(GIVEN)) return tag;
        CompoundTag out = tag.copy();
        out.putBoolean(GIVEN, true);
        for (String key : LISTS) {
            for (Tag t : out.getList(key, Tag.TAG_COMPOUND)) {
                CompoundTag entry = (CompoundTag) t;
                if (entry.contains("Count") || !entry.contains("count") && !entry.contains("components")) continue;
                CompoundTag old;
                try {
                    old = shape.old().apply(entry);
                } catch (RuntimeException | LinkageError unknown) {
                    continue; // it stays as it is saved
                }
                if (old == null || !old.contains("id")) continue;
                CompoundTag given = old.copy();
                given.put(ID, entry.get("id"));
                for (String k : old.getAllKeys()) entry.put(k, old.get(k));
                entry.put(GIVEN, given);
            }
        }
        return out;
    }

    /** The tag for the present game: the same one when {@link #give} did not hand it out, else a copy. */
    public static CompoundTag take(CompoundTag tag, Shape shape) {
        if (tag == null || !tag.contains(GIVEN)) return tag;
        CompoundTag out = tag.copy();
        out.remove(GIVEN);
        for (String key : LISTS) {
            if (!(out.get(key) instanceof ListTag list)) continue;
            ListTag now = new ListTag();
            for (Tag t : list) {
                if (!(t instanceof CompoundTag entry)) continue;
                CompoundTag same = unchanged(entry);
                if (same == null && !entry.contains(GIVEN) && !SavedLiving.older(entry)) same = entry; // never handed out in the old form
                if (same == null) {
                    CompoundTag old = entry.copy();
                    // another item than the one that was handed out: what the layer wrote beside its number names the old one
                    if (entry.get(GIVEN) instanceof CompoundTag given && !Objects.equals(given.get("id"), entry.get("id"))) {
                        for (String k : given.getAllKeys()) if (k.startsWith("mcc")) old.remove(k);
                    }
                    for (String k : new String[] {GIVEN, "count", "components"}) old.remove(k);
                    ItemStack stack = shape.stack().apply(old);
                    if (stack == null || stack.isEmpty()) continue;
                    same = (CompoundTag) stack.save(shape.registries().get());
                    if (entry.contains("Slot")) same.put("Slot", entry.get("Slot"));
                }
                now.add(same);
            }
            out.put(key, now);
        }
        return out;
    }

    /** The present form of an entry a mod was given and did not change; null for any other. */
    public static CompoundTag unchanged(CompoundTag entry) {
        if (!(entry.get(GIVEN) instanceof CompoundTag given)) return null;
        for (String k : new String[] {"id", "Count", "Damage", "tag", "ForgeCaps"}) if (!Objects.equals(given.get(k), entry.get(k))) return null;
        CompoundTag out = entry.copy();
        for (String k : given.getAllKeys()) out.remove(k);
        out.remove(GIVEN);
        out.put("id", given.get(ID));
        return out;
    }
}
