package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagList;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagString;
import legacyconnector.v1_7_10.net.minecraft.network.PacketBuffer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The books a mod's own book screen sends on the game's channels. */
class VanillaPayloads1710Test {
    @BeforeAll
    static void game() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @Test
    void anEditedBookIsRead() throws Exception {
        var edit = VanillaPayloads1710.bookEdit("MC|BEdit", sent(Items.writable_book, "title", "one", "two"), 3);
        assertEquals(3, edit.slot());
        assertEquals(List.of("one", "two"), edit.pages());
        assertTrue(edit.title().isEmpty());
    }

    /** 1.7.10's screen turned the stack into a written book before it sent it. */
    @Test
    void aSignedBookIsRead() throws Exception {
        assertEquals("title", VanillaPayloads1710.bookEdit("MC|BSign", sent(Items.written_book, "title", "one"), 0).title().orElseThrow());
        assertNull(VanillaPayloads1710.bookEdit("MC|BSign", sent(Items.writable_book, "title", "one"), 0));
    }

    @Test
    void whatTheOldServerRefusedIsIgnored() throws Exception {
        assertNull(VanillaPayloads1710.bookEdit("MC|BSign", sent(Items.written_book, "t".repeat(17), "one"), 0), "a title over 16 characters");
        assertNull(VanillaPayloads1710.bookEdit("MC|BEdit", sent(Items.writable_book, "title", "x".repeat(257)), 0), "a page over 256 characters");
        assertNull(VanillaPayloads1710.bookEdit("MC|BEdit", sent(Items.written_book, "title", "one"), 0));
        assertNull(VanillaPayloads1710.bookEdit("MC|BEdit", new byte[0], 0));
    }

    private static byte[] sent(Item item, String title, String... pages) throws Exception {
        ItemStack book = new ItemStack(item);
        NBTTagList list = new NBTTagList();
        for (String page : pages) list.appendTag(new NBTTagString(page));
        book.setTagInfo("pages", list);
        book.setTagInfo("title", new NBTTagString(title));
        book.setTagInfo("author", new NBTTagString("someone"));
        PacketBuffer buffer = new PacketBuffer(io.netty.buffer.Unpooled.buffer());
        buffer.writeItemStackToBuffer(book);
        byte[] out = new byte[buffer.readableBytes()];
        buffer.readBytes(out);
        return out;
    }
}
