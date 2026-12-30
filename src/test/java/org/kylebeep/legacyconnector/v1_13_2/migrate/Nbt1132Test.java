package org.kylebeep.legacyconnector.v1_13_2.migrate;

import static org.junit.jupiter.api.Assertions.*;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.EndTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import org.junit.jupiter.api.Test;

/** What 1.13.2's NBTTagList answers where the game's throws today. */
class Nbt1132Test {
    @Test
    void aPlaceTheListDoesNotHaveIsAnEndTag() {
        ListTag list = new ListTag();
        assertSame(EndTag.INSTANCE, Nbt1132.get(list, 0));
        CompoundTag part = new CompoundTag();
        assertTrue(Nbt1132.add(list, part));
        assertSame(part, Nbt1132.get(list, 0));
        assertSame(EndTag.INSTANCE, Nbt1132.get(list, 1));
        assertSame(EndTag.INSTANCE, Nbt1132.get(list, -1));
    }

    @Test
    void aTagOfAnotherKindIsNotTaken() {
        ListTag list = new ListTag();
        assertFalse(Nbt1132.add(list, EndTag.INSTANCE));
        CompoundTag part = new CompoundTag(), other = new CompoundTag();
        Nbt1132.add(list, part);
        assertFalse(Nbt1132.add(list, StringTag.valueOf("a")));
        assertSame(part, Nbt1132.set(list, 0, StringTag.valueOf("a")));
        assertSame(part, list.get(0));
        assertNull(Nbt1132.set(list, 1, other));
        assertSame(part, Nbt1132.set(list, 0, other));
        assertSame(other, list.get(0));
        assertEquals(1, list.size());
    }
}
