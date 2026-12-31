package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtAccounter;
import net.minecraft.nbt.NbtIo;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122;

/** A mod that reads a player's file finds the items as its game saved them, and the file stays one of the present game. */
class OldPlayerTagsTest {
    private CompoundTag saved;

    @BeforeEach
    void aSavedPlayer() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
        saved = new CompoundTag();
        saved.putInt("DataVersion", 3955);
        saved.putInt("playerGameType", 0);
        ListTag items = new ListTag();
        var hoe = new ItemStack(Items.IRON_HOE);
        hoe.setDamageValue(7);
        items.add(entry(hoe, 0));
        items.add(entry(new ItemStack(Items.STICK, 5), 1));
        saved.put("Inventory", items);
        saved.put("EnderItems", new ListTag());
    }

    private static CompoundTag entry(ItemStack stack, int slot) {
        CompoundTag tag = new CompoundTag();
        tag.putByte("Slot", (byte) slot);
        return (CompoundTag) stack.save(Stacks1122.registries(), tag);
    }

    private static byte[] bytes(CompoundTag tag) throws Exception {
        var out = new ByteArrayOutputStream();
        NbtIo.writeCompressed(tag, out);
        return out.toByteArray();
    }

    private static CompoundTag read(ByteArrayOutputStream out) throws Exception {
        return NbtIo.readCompressed(new ByteArrayInputStream(out.toByteArray()), NbtAccounter.unlimitedHeap());
    }

    @Test
    void of1122() throws Exception {
        var tag = legacyconnector.v1_12_2.net.minecraft.nbt.CompressedStreamTools.readCompressed(new ByteArrayInputStream(bytes(saved)));
        var items = tag.getTagList("Inventory", 10);
        assertTrue(items.getCompoundTagAt(0).hasKey("Count", 1));
        assertEquals(7, items.getCompoundTagAt(0).getShort("Damage"));
        assertEquals(5, items.getCompoundTagAt(1).getByte("Count"));
        assertEquals("minecraft:stick", items.getCompoundTagAt(1).getString("id"));

        var out = new ByteArrayOutputStream();
        legacyconnector.v1_12_2.net.minecraft.nbt.CompressedStreamTools.writeCompressed(tag, out);
        assertEquals(saved, read(out)); // nothing changed: the file as it was

        items.getCompoundTagAt(1).setByte("Count", (byte) 3);
        out.reset();
        legacyconnector.v1_12_2.net.minecraft.nbt.CompressedStreamTools.writeCompressed(tag, out);
        var now = read(out).getList("Inventory", 10);
        assertEquals(saved.getList("Inventory", 10).get(0), now.get(0));
        assertEquals(entry(new ItemStack(Items.STICK, 3), 1), now.get(1));
    }

    @Test
    void of1710() throws Exception {
        var tag = legacyconnector.v1_7_10.net.minecraft.nbt.CompressedStreamTools.readCompressed(new ByteArrayInputStream(bytes(saved)));
        var items = tag.getTagList("Inventory", 10);
        assertEquals(7, items.getCompoundTagAt(0).getShort("Damage"));
        assertEquals(5, items.getCompoundTagAt(1).getByte("Count"));

        var out = new ByteArrayOutputStream();
        legacyconnector.v1_7_10.net.minecraft.nbt.CompressedStreamTools.writeCompressed(tag, out);
        assertEquals(saved, read(out));

        items.getCompoundTagAt(1).setByte("Count", (byte) 3);
        out.reset();
        legacyconnector.v1_7_10.net.minecraft.nbt.CompressedStreamTools.writeCompressed(tag, out);
        assertEquals(entry(new ItemStack(Items.STICK, 3), 1), read(out).getList("Inventory", 10).get(1));
    }

    @Test
    void anotherFileIsLeftAlone() throws Exception {
        saved.remove("playerGameType");
        var tag = legacyconnector.v1_12_2.net.minecraft.nbt.CompressedStreamTools.readCompressed(new ByteArrayInputStream(bytes(saved)));
        assertFalse(tag.getTagList("Inventory", 10).getCompoundTagAt(0).hasKey("Count"));
        assertEquals(saved, tag.mcc$modern());
    }
}
