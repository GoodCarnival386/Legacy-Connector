package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import java.lang.reflect.Proxy;
import legacyconnector.v1_12_2.net.minecraft.entity.IMerchant;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerMerchant;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import org.junit.jupiter.api.Test;

/** The trade chosen in a mod's trading screen reaches the mod's own container. */
class VanillaPayloads1122Test {
    @org.junit.jupiter.api.BeforeAll
    static void game(@org.junit.jupiter.api.io.TempDir java.nio.file.Path gameDir) {
        if (net.neoforged.fml.loading.FMLPaths.GAMEDIR.get() == null) net.neoforged.fml.loading.FMLPaths.loadAbsolutePaths(gameDir);
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static final class Trader extends ContainerMerchant {
        int selected = -1;

        Trader() {
            super((IMerchant) Proxy.newProxyInstance(IMerchant.class.getClassLoader(), new Class<?>[] {IMerchant.class}, (p, m, a) -> null), null);
        }

        @Override
        public void setCurrentRecipeIndex(int index) {
            selected = index;
        }
    }

    @Test
    void theSelectedTradeIsSet() {
        Trader trader = new Trader();
        PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
        buffer.writeInt(3);
        assertTrue(VanillaPayloads1122.server("MC|TrSel", buffer, trader));
        assertEquals(3, trader.selected);
    }

    /** A mod's own beacon: the chosen effects reach its inventory and one payment is taken; without a payment nothing changes, as in the old game. */
    @Test
    void theChosenEffectsReachAModsBeacon() {
        var beacon = new legacyconnector.v1_12_2.net.minecraft.inventory.InventoryBasic("beacon", false, 1) {
            final int[] fields = new int[3];

            @Override
            public int getField(int id) {
                return fields[id];
            }

            @Override
            public void setField(int id, int value) {
                fields[id] = value;
            }
        };
        var player = new legacyconnector.v1_12_2.net.minecraft.inventory.InventoryBasic("player", false, 36);
        var open = new legacyconnector.v1_12_2.net.minecraft.inventory.ContainerBeacon(player, beacon);
        assertTrue(VanillaPayloads1122.server("MC|Beacon", effects(1, 10), open));
        assertEquals(0, beacon.getField(1));
        beacon.setInventorySlotContents(0, new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Items.EMERALD, 2));
        assertTrue(VanillaPayloads1122.server("MC|Beacon", effects(1, 10), open));
        assertEquals(1, beacon.getField(1));
        assertEquals(10, beacon.getField(2));
        assertEquals(1, beacon.getStackInSlot(0).getCount());
        assertTrue(VanillaPayloads1122.server("MC|Beacon", effects(1, 10), new Trader()), "another window open: read and ignored");
    }

    /** A mod's beacon window over the game's beacon: the effects are the beacon's. */
    @Test
    void theChosenEffectsReachTheGamesBeacon() {
        var beacon = new net.minecraft.world.level.block.entity.BeaconBlockEntity(net.minecraft.core.BlockPos.ZERO,
                net.minecraft.world.level.block.Blocks.BEACON.defaultBlockState());
        var tile = new legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityBeacon(beacon);
        tile.setInventorySlotContents(0, new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Items.EMERALD));
        var player = new legacyconnector.v1_12_2.net.minecraft.inventory.InventoryBasic("player", false, 36);
        assertTrue(VanillaPayloads1122.server("MC|Beacon", effects(1, 10), new legacyconnector.v1_12_2.net.minecraft.inventory.ContainerBeacon(player, tile)));
        var again = new legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityBeacon(beacon);
        assertEquals(1, again.getField(1), "speed");
        assertEquals(10, again.getField(2), "regeneration");
    }

    /** A book screen sends the whole stack; signed, too, it is still a book and quill in 1.12.2. */
    @Test
    void anEditedBookIsRead() throws Exception {
        var book = book("title", "one", "two");
        var edit = VanillaPayloads1122.bookEdit("MC|BEdit", sent(book), 3);
        assertEquals(3, edit.slot());
        assertEquals(java.util.List.of("one", "two"), edit.pages());
        assertTrue(edit.title().isEmpty());
        assertEquals("title", VanillaPayloads1122.bookEdit("MC|BSign", sent(book), 0).title().orElseThrow());
        assertEquals(null, VanillaPayloads1122.bookEdit("MC|BSign", sent(book("t".repeat(33), "one")), 0), "a title over 32 characters");
        assertEquals(null, VanillaPayloads1122.bookEdit("MC|BEdit", sent(legacyconnector.v1_12_2.net.minecraft.item.ItemStack.EMPTY), 0));
        String odd = "\u0001".repeat(9000);
        String page = VanillaPayloads1122.bookEdit("MC|BSign", sent(book("title", odd)), 0).pages().get(0);
        assertTrue(net.minecraft.world.item.component.WrittenBookContent.CONTENT_CODEC.encodeStart(com.mojang.serialization.JsonOps.INSTANCE,
                net.minecraft.network.chat.Component.literal(page)).isSuccess(), "a signed page can be saved whatever is in it");
        assertEquals(1024, VanillaPayloads1122.bookEdit("MC|BEdit", sent(book("title", "x".repeat(2000))), 0).pages().get(0).length(), "a longer page could not be saved");
    }

    private static legacyconnector.v1_12_2.net.minecraft.item.ItemStack book(String title, String... pages) {
        var book = new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Items.WRITABLE_BOOK);
        var list = new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagList();
        for (String page : pages) list.appendTag(new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagString(page));
        book.setTagInfo("pages", list);
        book.setTagInfo("title", new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagString(title));
        book.setTagInfo("author", new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagString("someone"));
        return book;
    }

    private static PacketBuffer sent(legacyconnector.v1_12_2.net.minecraft.item.ItemStack stack) {
        return new PacketBuffer(Unpooled.buffer()).writeItemStack(stack);
    }

    private static PacketBuffer effects(int primary, int secondary) {
        PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
        buffer.writeInt(primary);
        buffer.writeInt(secondary);
        return buffer;
    }

    @Test
    void otherChannelsAreLeftAlone() {
        assertFalse(VanillaPayloads1122.server("MC|Unknown", new PacketBuffer(Unpooled.buffer()), null));
        assertFalse(VanillaPayloads1122.handle("somemod", new byte[0], legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.Side.SERVER, null));
    }
}
