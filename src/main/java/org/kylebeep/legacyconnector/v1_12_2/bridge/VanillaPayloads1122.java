package org.kylebeep.legacyconnector.v1_12_2.bridge;

import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.inventory.Container;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerMerchant;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerRepair;
import legacyconnector.v1_12_2.net.minecraft.network.NetHandlerPlayServer;
import legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_12_2.net.minecraft.village.MerchantRecipeList;
import legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.Side;
import org.kylebeep.legacyconnector.core.network.LegacyBuffers;
import org.slf4j.LoggerFactory;

/**
 * The game's own 1.12.2 custom payload channels. A mod with a trader of its own sends the trades to the client on {@code MC|TrList} when its window opens,
 * as the game did for villagers (TF2 Stuff's mercenaries: without them the client shows trades it rolled itself, which the server does not know), and the
 * trading screen answers with the selected trade on {@code MC|TrSel}; anvil screens of mods send {@code MC|ItemName}, beacon screens the chosen effects on {@code MC|Beacon},
 * book screens the edited book on {@code MC|BEdit} or {@code MC|BSign}.
 */
public final class VanillaPayloads1122 {
    private VanillaPayloads1122() {}

    /** Whether the channel was one of the game's; called when no mod registered it. */
    static boolean handle(String channel, byte[] data, Side side, Object netHandler) {
        if (!channel.startsWith("MC|")) return false;
        try {
            PacketBuffer buffer = new PacketBuffer(LegacyBuffers.wrap(data));
            if (side == Side.CLIENT) {
                if (!channel.equals("MC|TrList")) return false;
                int windowId = buffer.readInt();
                Client.trades(windowId, MerchantRecipeList.readFromBuf(buffer));
                return true;
            }
            if (!(netHandler instanceof NetHandlerPlayServer server) || server.player == null) return false;
            if (channel.equals("MC|BEdit") || channel.equals("MC|BSign")) {
                var player = server.player.mcc$serverPlayer();
                if (player != null) org.kylebeep.legacyconnector.core.network.OldBookEdits.accept(player, bookEdit(channel, buffer, player.getInventory().selected));
                return true;
            }
            if (channel.equals("MC|Beacon")) {
                var player = server.player.mcc$serverPlayer(); // as the game asks for its own beacon packet
                if (player != null && player.containerMenu instanceof net.minecraft.world.inventory.BeaconMenu menu && !menu.stillValid(player)) return true;
            }
            return server(channel, buffer, EntityPlayer.mcc$get$openContainer(server.player));
        } catch (java.io.IOException | RuntimeException e) {
            LoggerFactory.getLogger("LegacyConnector/FmlChannels").debug("A message on {} could not be read: {}", channel, e.toString());
            return true;
        }
    }

    /** What a book screen sent: the edited stack, a book and quill also when it is signed. Null when it is not a valid book, as 1.12.2 checked it. */
    static net.minecraft.network.protocol.game.ServerboundEditBookPacket bookEdit(String channel, PacketBuffer buffer, int slot) throws java.io.IOException {
        boolean signed = channel.equals("MC|BSign");
        var book = buffer.readItemStack();
        if (book.isEmpty() || book.getItem() != legacyconnector.v1_12_2.net.minecraft.init.Items.WRITABLE_BOOK) return null;
        var tag = book.getTagCompound();
        if (signed ? !legacyconnector.v1_12_2.net.minecraft.item.ItemWrittenBook.validBookTagContents(tag)
                : !legacyconnector.v1_12_2.net.minecraft.item.ItemWritableBook.isNBTValid(tag)) return null;
        var list = tag.getTagList("pages", 8);
        java.util.List<String> pages = new java.util.ArrayList<>();
        for (int i = 0; i < list.tagCount(); i++) pages.add(list.getStringTagAt(i));
        return org.kylebeep.legacyconnector.core.network.OldBookEdits.packet(slot, pages, signed ? tag.getString("title") : null);
    }

    static boolean server(String channel, PacketBuffer buffer, Container open) {
        switch (channel) {
            case "MC|TrSel" -> {
                int trade = buffer.readInt();
                if (open instanceof ContainerMerchant merchant) merchant.setCurrentRecipeIndex(trade);
            }
            case "MC|ItemName" -> {
                if (!(open instanceof ContainerRepair repair)) return true;
                String name = buffer.readableBytes() < 1 ? "" : net.minecraft.util.StringUtil.filterText(buffer.readString(32767));
                if (name.length() <= 35) repair.updateItemName(name);
            }
            case "MC|Beacon" -> {
                int primary = buffer.readInt(), secondary = buffer.readInt();
                if (!(open instanceof legacyconnector.v1_12_2.net.minecraft.inventory.ContainerBeacon beacon)) return true;
                if (open instanceof org.kylebeep.legacyconnector.v1_12_2.gui.ModernMenuView1122 view && view.mcc$modern() instanceof net.minecraft.world.inventory.BeaconMenu menu) {
                    menu.updateEffects(effect(primary), effect(secondary)); // the game's own beacon takes the payment itself
                } else if (beacon.getSlot(0).getHasStack()) {
                    beacon.getSlot(0).decrStackSize(1);
                    var tile = beacon.getTileEntity();
                    tile.setField(1, primary);
                    tile.setField(2, secondary);
                    tile.markDirty();
                }
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    private static java.util.Optional<net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect>> effect(int id) {
        var potion = legacyconnector.v1_12_2.net.minecraft.potion.Potion.getPotionById(id);
        return java.util.Optional.ofNullable(potion == null ? null : potion.mcc$modern());
    }

    /** Client classes, never loaded on a dedicated server. */
    private static final class Client {
        static void trades(int windowId, MerchantRecipeList trades) {
            var minecraft = legacyconnector.v1_12_2.net.minecraft.client.Minecraft.getMinecraft();
            if (!(legacyconnector.v1_12_2.net.minecraft.client.Minecraft.mcc$get$currentScreen(minecraft)
                    instanceof legacyconnector.v1_12_2.net.minecraft.client.gui.GuiMerchant gui) || gui.getMerchant() == null) return;
            var player = net.minecraft.client.Minecraft.getInstance().player;
            if (player != null && player.containerMenu.containerId == windowId) gui.getMerchant().setRecipes(trades);
        }
    }
}
