package org.kylebeep.legacyconnector.v1_13_2.migrate;

import net.minecraft.nbt.EndTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

/** 1.13.2's tag list did not throw: a place it does not have holds an end tag, and a tag of another kind is not taken. 1.14 made both an exception. */
public final class Nbt1132 {
    private Nbt1132() {}

    /** {@code list.get(index)}. */
    public static Tag get(ListTag list, int index) {
        return index >= 0 && index < list.size() ? list.get(index) : EndTag.INSTANCE;
    }

    /** {@code list.set(index, tag)}: the tag that was there; null, and nothing changed, for a place the list does not have. */
    public static Tag set(ListTag list, int index, Tag tag) {
        if (tag.getId() != Tag.TAG_END && (index < 0 || index >= list.size())) return null;
        Tag old = list.get(index);
        list.setTag(index, tag); // refuses an end tag and another kind
        return old;
    }

    /** {@code list.add(tag)}: whether it was taken. */
    public static boolean add(ListTag list, Tag tag) {
        return list.addTag(list.size(), tag);
    }
}
