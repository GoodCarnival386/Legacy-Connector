package legacyconnector.v1_7_10.net.minecraft.client.gui.inventory;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.inventory.Container;
import legacyconnector.v1_7_10.net.minecraft.inventory.ICrafting;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/** 1.7.10's listener of the creative screen: a slot that changed is told to the server (mods with a creative screen of their own use it). */
public class CreativeCrafting implements ICrafting {
    private final Minecraft mc;

    public CreativeCrafting(Minecraft mc) {
        this.mc = mc;
    }

    @Override
    public void sendContainerAndContentsToPlayer(Container container, List items) {}

    @Override
    public void sendSlotContents(Container container, int slot, ItemStack stack) {
        mc.playerController.sendSlotPacket(stack, slot);
    }

    @Override
    public void sendProgressBarUpdate(Container container, int id, int value) {}
}
