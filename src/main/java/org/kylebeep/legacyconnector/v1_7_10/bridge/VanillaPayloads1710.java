package org.kylebeep.legacyconnector.v1_7_10.bridge;

import java.nio.charset.StandardCharsets;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP;

/**
 * Vanilla's own 1.7.10 custom payload channels a legacy client sends ({@code new C17PacketCustomPayload("MC|ItemName",
 * ...)}: Railcraft's anvil): handled on the server as 1.7.10 did, for legacy containers and modern menus alike.
 */
public final class VanillaPayloads1710 {
    private VanillaPayloads1710() {}

    /**
     * On the client: a mod with a trader of its own sends the trades when its window opens ({@code MC|TrList}, as the game did for villagers); without them
     * the window shows trades the client made up itself, which the server does not know. True if the channel was that one.
     */
    static boolean handleClient(String channel, byte[] data) {
        if (!channel.equals("MC|TrList")) return false;
        try {
            var buffer = new legacyconnector.v1_7_10.net.minecraft.network.PacketBuffer(io.netty.buffer.Unpooled.wrappedBuffer(data));
            int window = buffer.readInt();
            Client.trades(window, legacyconnector.v1_7_10.net.minecraft.village.MerchantRecipeList.func_151390_b(buffer));
        } catch (RuntimeException e) {
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/FmlChannels").debug("The trades of a trader could not be read: {}", e.toString());
        }
        return true;
    }

    /** Client classes, never loaded on a dedicated server. */
    private static final class Client {
        static void trades(int window, legacyconnector.v1_7_10.net.minecraft.village.MerchantRecipeList trades) {
            var minecraft = legacyconnector.v1_7_10.net.minecraft.client.Minecraft.getMinecraft();
            var player = net.minecraft.client.Minecraft.getInstance().player;
            if (player == null || player.containerMenu.containerId != window) return;
            if (legacyconnector.v1_7_10.net.minecraft.client.Minecraft.mcc$get$currentScreen(minecraft) instanceof legacyconnector.v1_7_10.net.minecraft.client.gui.GuiMerchant gui
                    && gui.getMerchant() != null) gui.getMerchant().setRecipes(trades);
        }
    }

    public static void handleServer(String channel, byte[] data, EntityPlayerMP player) {
        if (player == null) return;
        net.minecraft.server.level.ServerPlayer sp = player.mcc$serverPlayer();
        switch (channel) {
            case "MC|BEdit", "MC|BSign" -> org.kylebeep.legacyconnector.core.network.OldBookEdits.accept(sp, bookEdit(channel, data, sp.getInventory().selected));
            case "MC|ItemName" -> {
                String name = data == null || data.length == 0 ? "" : net.minecraft.util.StringUtil.filterText(new String(data, StandardCharsets.UTF_8));
                if (name.length() > 30) return;
                if (sp.containerMenu instanceof net.minecraft.world.inventory.AnvilMenu anvil) {
                    if (anvil.stillValid(sp)) anvil.setItemName(name);
                } else if (EntityPlayer.mcc$get$openContainer(player) instanceof legacyconnector.v1_7_10.net.minecraft.inventory.ContainerRepair repair) {
                    repair.updateItemName(name);
                }
            }
            case "MC|TrSel" -> {
                if (data == null || data.length < 4) return;
                int trade = java.nio.ByteBuffer.wrap(data).getInt();
                if (sp.containerMenu instanceof net.minecraft.world.inventory.MerchantMenu merchant && merchant.stillValid(sp)) {
                    merchant.setSelectionHint(trade);
                    merchant.tryMoveItems(trade);
                } else if (EntityPlayer.mcc$get$openContainer(player) instanceof legacyconnector.v1_7_10.net.minecraft.inventory.ContainerMerchant own) {
                    own.setCurrentRecipeIndex(trade); // a mod's own trader
                }
            }
            case "MC|Beacon" -> {
                if (data == null || data.length < 8) return;
                var buf = java.nio.ByteBuffer.wrap(data);
                int primary = buf.getInt(), secondary = buf.getInt();
                if (sp.containerMenu instanceof net.minecraft.world.inventory.BeaconMenu beacon) {
                    if (beacon.stillValid(sp)) beacon.updateEffects(effect(primary), effect(secondary));
                } else if (EntityPlayer.mcc$get$openContainer(player) instanceof legacyconnector.v1_7_10.net.minecraft.inventory.ContainerBeacon own
                        && own.getSlot(0).getHasStack()) { // a mod's own beacon
                    own.getSlot(0).decrStackSize(1);
                    var tile = own.func_148327_e();
                    tile.setPrimaryEffect(primary);
                    tile.setSecondaryEffect(secondary);
                    tile.markDirty();
                }
            }
            default -> {
            }
        }
    }

    /** What a book screen sent: the edited stack. Null when it is not a valid book, as 1.7.10 checked it (pages up to 256 characters, a title up to 16). */
    static net.minecraft.network.protocol.game.ServerboundEditBookPacket bookEdit(String channel, byte[] data, int slot) {
        boolean signed = channel.equals("MC|BSign");
        try {
            var book = new legacyconnector.v1_7_10.net.minecraft.network.PacketBuffer(io.netty.buffer.Unpooled.wrappedBuffer(data == null ? new byte[0] : data)).readItemStackFromBuffer();
            if (book == null || book.getItem() != (signed ? legacyconnector.v1_7_10.net.minecraft.init.Items.written_book : legacyconnector.v1_7_10.net.minecraft.init.Items.writable_book)) return null;
            var tag = book.getTagCompound();
            if (signed ? !legacyconnector.v1_7_10.net.minecraft.item.ItemEditableBook.validBookTagContents(tag)
                    : !legacyconnector.v1_7_10.net.minecraft.item.ItemWritableBook.validBookPageTagContents(tag)) return null;
            var list = tag.getTagList("pages", 8);
            java.util.List<String> pages = new java.util.ArrayList<>();
            for (int i = 0; i < list.tagCount(); i++) pages.add(list.getStringTagAt(i));
            return org.kylebeep.legacyconnector.core.network.OldBookEdits.packet(slot, pages, signed ? tag.getString("title") : null);
        } catch (java.io.IOException | RuntimeException e) {
            org.slf4j.LoggerFactory.getLogger("LegacyConnector/FmlChannels").debug("A book edit could not be read: {}", e.toString());
            return null;
        }
    }

    private static java.util.Optional<net.minecraft.core.Holder<net.minecraft.world.effect.MobEffect>> effect(int legacyId) {
        if (legacyId <= 0) return java.util.Optional.empty();
        var inst = new legacyconnector.v1_7_10.net.minecraft.potion.PotionEffect(legacyId, 1).mcc$modern();
        return inst == null ? java.util.Optional.empty() : java.util.Optional.of(inst.getEffect());
    }
}
