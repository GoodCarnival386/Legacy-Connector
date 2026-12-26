package org.kylebeep.legacyconnector.compat.nei;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import legacyconnector.v1_7_10.codechicken.nei.NEIServerUtils;
import legacyconnector.v1_7_10.cpw.mods.fml.common.event.FMLInterModComms;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The messages mods send to GTNH's NEI instead of calling it: the machines that run a handler's recipes ({@code registerCatalystInfo},
 * {@code removeCatalystInfo}) and the item on its tab ({@code registerHandlerInfo}). The sizes and buttons the last one also sets belong to NEI's
 * own recipe page.
 */
public final class NeiMessages {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/NEI");
    /** The tab's item by handler name (its class). */
    private static final Map<String, ItemStack> ICONS = new ConcurrentHashMap<>();

    private NeiMessages() {}

    static void process() {
        int machines = 0;
        for (var message : FMLInterModComms.mcc$drain("NotEnoughItems")) {
            try {
                if (message.isNBTMessage() && take(message.key, message.getNBTValue())) machines++;
            } catch (RuntimeException | LinkageError e) {
                LOG.warn("The message {} of {} to NEI failed: {}", message.key, message.getSender(), e.toString());
            }
        }
        if (machines > 0) LOG.info("{} machines and tab items from messages to NEI", machines);
    }

    /** Whether the message named an item there is. */
    static boolean take(String key, NBTTagCompound tag) {
        if (key == null || !tag.hasKey("itemName")) return false;
        ItemStack stack = NEIServerUtils.getModdedItem(tag.getString("itemName"), tag.getString("nbtInfo"));
        if (stack == null) {
            LOG.debug("{}: no item {}", key, tag.getString("itemName"));
            return false;
        }
        switch (key) {
            case "registerCatalystInfo" -> NeiBridge.addCatalyst(tag.getString("handlerID"), stack);
            case "removeCatalystInfo" -> NeiBridge.removeCatalyst(tag.getString("handlerID"), stack);
            case "registerHandlerInfo" -> ICONS.put(tag.getString("handler"), stack);
            default -> {
                return false;
            }
        }
        return true;
    }

    /** The item of the tab of the first of these handler names that has one, or null. */
    static ItemStack icon(Iterable<String> handlerNames) {
        for (String name : handlerNames) {
            ItemStack stack = ICONS.get(name);
            if (stack != null) return stack;
            var info = legacyconnector.v1_7_10.codechicken.nei.recipe.GuiRecipeTab.handlerMap.get(name);
            if (info != null && info.getItemStack() != null) return info.getItemStack();
        }
        return null;
    }
}
