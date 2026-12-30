package org.kylebeep.legacyconnector.compat.jei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import legacyconnector.v1_12_2.mezz.jei.api.ISubtypeRegistry.ISubtypeInterpreter;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Items JEI tells apart by their whole tag: equal tags are the same subtype, in whatever order their keys were written (an energy cell had no recipe, #311). */
class JeiTagSubtypes1122Test {
    private static ItemStack cell(int level, String... order) {
        var tag = new NBTTagCompound();
        for (String key : order) {
            if (key.equals("SideCache")) tag.setByteArray(key, new byte[] {2, 1, 1, 1, 1, 1});
            else tag.setByte(key, (byte) (key.equals("Level") ? level : 0));
        }
        var stack = new ItemStack(Items.STICK);
        stack.setTagCompound(tag);
        return stack;
    }

    @Test
    void theOrderOfTheKeysDoesNotMatter() {
        GameForTests.boot();
        var listed = cell(0, "Facing", "SideCache", "RSControl", "Energy", "Level", "Send", "Recv");
        var made = cell(0, "Energy", "Facing", "Level", "RSControl", "Recv", "Send", "SideCache");
        assertNotEquals(listed.getTagCompound().toString(), made.getTagCompound().toString(), "these two keys share a bucket of the map");
        assertEquals(Jei1122Bridge.Subtypes.tagText(listed), Jei1122Bridge.Subtypes.tagText(made));
        assertNotEquals(Jei1122Bridge.Subtypes.tagText(listed), Jei1122Bridge.Subtypes.tagText(cell(1, "Level", "Energy")));
        assertEquals(ISubtypeInterpreter.NONE, Jei1122Bridge.Subtypes.tagText(new ItemStack(Items.STICK)));
    }
}
