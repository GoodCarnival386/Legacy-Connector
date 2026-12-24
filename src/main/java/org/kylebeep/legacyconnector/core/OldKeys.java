package org.kylebeep.legacyconnector.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;

/**
 * What only the old game wrote about an entity, beside what the present game wrote about the same things: a mod finds the health, equipment and effects
 * where its game had them. Read back, an old key counts only where a mod changed it: the present one says more (a stack's components).
 */
public final class OldKeys {
    private static final String WRITTEN = "LegacyConnectorOld";

    private OldKeys() {}

    /** Adds the keys of {@code old} that {@code tag} does not have. */
    public static void add(CompoundTag tag, CompoundTag old) {
        CompoundTag written = new CompoundTag();
        for (String key : old.getAllKeys()) {
            if (tag.contains(key)) continue;
            tag.put(key, old.get(key));
            written.put(key, old.get(key).copy());
        }
        tag.put(WRITTEN, written);
    }

    /** Before another save into the same tag. */
    public static void forget(CompoundTag tag) {
        if (!(tag.get(WRITTEN) instanceof CompoundTag written)) return;
        for (String key : written.getAllKeys()) tag.remove(key);
        tag.remove(WRITTEN);
    }

    /** The tag without the old keys no mod changed; the same one when {@link #add} did not write it. */
    public static CompoundTag present(CompoundTag tag) {
        if (!(tag.get(WRITTEN) instanceof CompoundTag written)) return tag;
        CompoundTag out = new CompoundTag();
        for (String key : tag.getAllKeys()) {
            if (!key.equals(WRITTEN) && !(written.contains(key) && written.get(key).equals(tag.get(key)))) out.put(key, tag.get(key));
        }
        if (written.contains("CustomName") && out.contains("CustomName", Tag.TAG_STRING)) SavedName.plain(out);
        return out;
    }

    /** Whether a mod changed one of them. */
    public static boolean changed(CompoundTag tag) {
        if (!(tag.get(WRITTEN) instanceof CompoundTag written)) return false;
        for (String key : written.getAllKeys()) if (tag.contains(key) && !written.get(key).equals(tag.get(key))) return true;
        return false;
    }
}
