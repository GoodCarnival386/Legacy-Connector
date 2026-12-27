package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_12_2.net.minecraft.client.gui.inventory.GuiContainerCreative;
import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.ContainerCreative;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class CreativeInventoryLifetimeTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void logoutClearsBothSharedCreativeGridsWithoutReplacingThem() throws Exception {
        var shownField = ContainerCreative.class.getDeclaredField("SHOWN");
        shownField.setAccessible(true);
        var shown = (legacyconnector.v1_7_10.net.minecraft.inventory.InventoryBasic) shownField.get(null);
        var original = GuiContainerCreative.basicInventory;
        var replacement = new legacyconnector.v1_12_2.net.minecraft.inventory.InventoryBasic("test", true, 45);
        var stack1710 = new legacyconnector.v1_7_10.net.minecraft.item.ItemStack(legacyconnector.v1_7_10.net.minecraft.init.Items.apple);
        var stack1122 = new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Items.APPLE);
        int last = shown.getSizeInventory() - 1;
        try {
            GuiContainerCreative.basicInventory = replacement;
            shown.setInventorySlotContents(last, stack1710);
            replacement.setInventorySlotContents(44, stack1122);
            assertSame(stack1710, shown.getStackInSlot(last));
            assertSame(stack1122, replacement.getStackInSlot(44));

            WorldStateReset.clientLoggedOut();

            assertSame(shown, shownField.get(null));
            assertSame(replacement, GuiContainerCreative.basicInventory);
            assertNull(shown.getStackInSlot(last));
            assertSame(legacyconnector.v1_12_2.net.minecraft.item.ItemStack.EMPTY, replacement.getStackInSlot(44));
            assertEquals(45, replacement.getSizeInventory());
        } finally {
            shown.getStackInSlotOnClosing(last);
            GuiContainerCreative.basicInventory = original;
        }
    }
}