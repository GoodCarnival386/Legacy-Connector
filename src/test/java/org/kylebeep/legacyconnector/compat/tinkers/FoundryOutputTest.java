package org.kylebeep.legacyconnector.compat.tinkers;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** An add-on casts a stack with a tag (Lucraft Core's Infinity Gauntlet, #799): the native recipe keeps it, in the form the native mods read. */
class FoundryOutputTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theTagOfACastStackIsWritten() {
        var stack = new ItemStack(Items.STICK);
        assertEquals("{\"item\":\"minecraft:stick\"}", FoundryOut.output(stack).toString());
        var tag = new CompoundTag();
        tag.putBoolean("Fist", true);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        var written = FoundryOut.output(stack);
        assertEquals("{\"item\":\"minecraft:stick\",\"nbt\":{\"Fist\":1}}", written.toString());
        assertEquals(tag, com.mojang.serialization.JsonOps.INSTANCE.convertTo(net.minecraft.nbt.NbtOps.INSTANCE, written.get("nbt")));
    }
}
