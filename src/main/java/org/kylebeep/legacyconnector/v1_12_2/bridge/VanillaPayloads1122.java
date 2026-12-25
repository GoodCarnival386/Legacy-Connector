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
 * trading screen answers with the selected trade on {@code MC|TrSel}; anvil screens of mods send {@code MC|ItemName}.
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
            return server(channel, buffer, EntityPlayer.mcc$get$openContainer(server.player));
        } catch (java.io.IOException | RuntimeException e) {
            LoggerFactory.getLogger("LegacyConnector/FmlChannels").debug("A message on {} could not be read: {}", channel, e.toString());
            return true;
        }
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
            default -> {
                return false;
            }
        }
        return true;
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
