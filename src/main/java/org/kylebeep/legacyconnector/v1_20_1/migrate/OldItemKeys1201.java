package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.List;
import java.util.function.UnaryOperator;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NumericTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;

/**
 * The items in the saved data of the game's block entities and entities, for mods up to 1.20.1. They were {@code id}, {@code Count} and {@code tag} there; the
 * game now writes {@code id}, {@code count} and {@code components}, so a mod that asked a chest for its data and read or changed {@code Items[0].Count} found
 * nothing. A mod gets the old keys beside today's ({@link #shown}); what it hands back is read by the old keys where it changed them, and the game gets it in
 * its own form ({@link #present}). {@link ItemStackNbt} knows both forms of one stack.
 */
public final class OldItemKeys1201 {
    private OldItemKeys1201() {}

    /** Data the game has written, for a mod. The tag itself when no item is in it; it is never changed. */
    public static CompoundTag shown(CompoundTag tag) {
        return tag == null ? null : (CompoundTag) walk(tag, OldItemKeys1201::show);
    }

    /** The same in the tag of the caller, who may keep it instead of the answer. */
    private static CompoundTag showIn(CompoundTag tag) {
        CompoundTag shown = shown(tag);
        if (shown != tag) for (String key : shown.getAllKeys()) if (tag.get(key) != shown.get(key)) tag.put(key, shown.get(key));
        return tag;
    }

    /** Data of a mod (or of an old world, kept by one) for the game to read. The tag itself when no item is in it; it is never changed. */
    public static CompoundTag present(CompoundTag tag) {
        return tag == null ? null : (CompoundTag) walk(tag, OldItemKeys1201::read);
    }

    private static Tag walk(Tag tag, UnaryOperator<CompoundTag> entry) {
        if (tag instanceof CompoundTag c) {
            CompoundTag stack = entry.apply(c);
            if (stack != null) return stack;
            CompoundTag out = null;
            for (String key : c.getAllKeys()) {
                if (key.equals("components")) continue; // today's form is the game's own
                Tag was = c.get(key), now = walk(was, entry);
                if (now == was) continue;
                if (out == null) {
                    out = new CompoundTag();
                    for (String k : c.getAllKeys()) out.put(k, c.get(k));
                }
                out.put(key, now);
            }
            return out == null ? c : out;
        }
        if (!(tag instanceof ListTag list) || list.getElementType() != Tag.TAG_COMPOUND && list.getElementType() != Tag.TAG_LIST) return tag;
        ListTag out = new ListTag();
        boolean changed = false;
        for (Tag was : list) {
            Tag now = walk(was, entry);
            changed |= now != was;
            // a slot a mod has emptied (Count 0): the game's reader reports an entry without an item
            if (now != was && now instanceof CompoundTag c && !c.contains("id") && c.contains("Slot")) continue;
            out.add(now);
        }
        return changed ? out : list;
    }

    private static boolean item(CompoundTag tag) {
        if (!tag.contains("id", Tag.TAG_STRING)) return false;
        ResourceLocation id = ResourceLocation.tryParse(tag.getString("id"));
        return id != null && BuiltInRegistries.ITEM.containsKey(id);
    }

    /** A stack as the game's codec writes it, with the old keys; null for anything else, also a mod's own tag with a number of another kind. */
    private static CompoundTag show(CompoundTag tag) {
        if (!tag.contains("count", Tag.TAG_INT) || tag.contains("Count") || tag.getInt("count") < 1 || tag.getInt("count") > 99 || !item(tag)) return null;
        ItemStack stack = ItemStackNbt.of(tag);
        return stack.isEmpty() ? null : ItemStackNbt.save(stack, tag.copy());
    }

    /** A stack with old keys, with today's made from what they say now; null for anything else. */
    private static CompoundTag read(CompoundTag tag) {
        boolean counted = tag.get("Count") instanceof NumericTag n && n.getAsLong() == n.getAsByte();
        if (!counted && (tag.contains("Count") || !tag.contains(ItemStackNbt.WRITTEN)) || !item(tag)) return null;
        ItemStack stack = ItemStackNbt.of(tag);
        CompoundTag out = tag.copy();
        for (String key : List.of("id", "Count", "count", "tag", "components", ItemStackNbt.WRITTEN)) out.remove(key);
        if (stack.isEmpty()) return out;
        ItemStackNbt.save(stack, out);
        // the game's reader takes no more than 99; a mod's reads the old key, which is another then
        if (stack.getCount() > 99 && stack.getCount() <= Byte.MAX_VALUE) out.putInt("count", 99);
        return out;
    }

    // ------------------------------------------------------------------ entities

    /** {@code entity.saveWithoutId(tag)}. */
    public static CompoundTag saveWithoutId(Entity entity, CompoundTag tag) {
        return showIn(entity.saveWithoutId(tag));
    }

    /** {@code entity.save(tag)}. */
    public static boolean save(Entity entity, CompoundTag tag) {
        boolean saved = entity.save(tag);
        if (saved) showIn(tag);
        return saved;
    }

    /** {@code entity.saveAsPassenger(tag)}. */
    public static boolean saveAsPassenger(Entity entity, CompoundTag tag) {
        boolean saved = entity.saveAsPassenger(tag);
        if (saved) showIn(tag);
        return saved;
    }

    /** {@code entity.load(tag)}. */
    public static void load(Entity entity, CompoundTag tag) {
        entity.load(present(tag));
    }

    /** {@code EntityType.loadEntitiesRecursive(tags, level)}. */
    public static List<? extends Tag> presentAll(List<? extends Tag> tags) {
        return tags.stream().map(tag -> tag instanceof CompoundTag c ? present(c) : tag).toList();
    }
}
