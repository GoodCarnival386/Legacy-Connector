package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityFurnace;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.bridge.CoremodSites1122;

/** A coremod's hook first in TileEntityFurnace.isItemFuel: the method returns what the patched one did, in the old furnace and for the game's own. */
class CoremodFurnaceFuelTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    public static boolean isDiamond(ItemStack stack) {
        return stack != null && stack.getItem() == Items.diamond;
    }

    public static boolean isDiamond1122(legacyconnector.v1_12_2.net.minecraft.item.ItemStack stack) {
        return stack.getItem() == legacyconnector.v1_12_2.net.minecraft.init.Items.DIAMOND;
    }

    private static AutoCloseable hook(String answer) throws Exception {
        return BiomeAmounts1710.hook(CoremodSitesWorld.FURNACE_FUEL, CoremodFurnaceFuelTest.class.getMethod("isDiamond", ItemStack.class),
                "(Lnet/minecraft/item/ItemStack;)Z", answer.isEmpty() ? "" : CoremodSites.ANSWER + answer);
    }

    private static boolean fuel(legacyconnector.v1_7_10.net.minecraft.item.Item item) {
        return TileEntityFurnace.isItemFuel(new ItemStack(item));
    }

    @Test
    void returnTrueWhenTheHookSaysSo() throws Exception {
        assertFalse(fuel(Items.diamond));
        try (var hooked = hook("true=true")) {
            assertTrue(fuel(Items.diamond));
            assertTrue(fuel(Items.coal), "the method went on");
            assertFalse(fuel(Items.apple));
            assertTrue(new TileEntityFurnace().isItemValidForSlot(1, new ItemStack(Items.diamond)));
            assertEquals(Boolean.TRUE, CoremodSitesWorld.furnaceFuel(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND)));
            assertNull(CoremodSitesWorld.furnaceFuel(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COAL)));
            assertEquals(0, TileEntityFurnace.getItemBurnTime(new ItemStack(Items.diamond)), "as in 1.7.10 the burn time is not asked of the hook");
        }
        assertFalse(fuel(Items.diamond));
    }

    @Test
    void theOtherWaysToReturn() throws Exception {
        try (var hooked = hook("false=false")) {
            assertFalse(fuel(Items.coal));
            assertFalse(fuel(Items.diamond), "the method went on");
        }
        try (var hooked = hook("true=false")) {
            assertFalse(fuel(Items.diamond));
            assertTrue(fuel(Items.coal));
        }
        try (var hooked = hook("value")) {
            assertTrue(fuel(Items.diamond));
            assertFalse(fuel(Items.coal));
        }
        try (var hooked = hook("")) {
            assertFalse(fuel(Items.diamond), "what the method returned is not known: nothing changes");
            assertTrue(fuel(Items.coal));
        }
    }

    @Test
    void of1122() throws Exception {
        var diamond = new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Items.DIAMOND);
        var slot = new legacyconnector.v1_12_2.net.minecraft.inventory.SlotFurnaceFuel(new legacyconnector.v1_12_2.net.minecraft.inventory.InventoryBasic("Box", true, 1), 0, 0, 0);
        assertFalse(slot.isItemValid(diamond));
        try (var hooked = BiomeAmounts1710.hook(CoremodSites1122.FURNACE_FUEL,
                CoremodFurnaceFuelTest.class.getMethod("isDiamond1122", legacyconnector.v1_12_2.net.minecraft.item.ItemStack.class),
                "(Lnet/minecraft/item/ItemStack;)Z", CoremodSites.ANSWER + "true=true")) {
            assertTrue(slot.isItemValid(diamond));
            assertTrue(legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityFurnace.isItemFuel(diamond));
            assertEquals(Boolean.TRUE, CoremodSitesWorld.furnaceFuel(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.DIAMOND)));
        }
    }

    /** The ninth column of the loader's list. */
    @Test
    void theListSaysWhatTheMethodReturns() {
        String key = "net/minecraft/tileentity/TileEntityFurnace.func_145954_b(Lnet/minecraft/item/ItemStack;)Z#after:aload 0";
        var index = new CoremodHookIndex();
        index.add(key + "\tmod/Hooks\tfuel\t(Lnet/minecraft/item/ItemStack;)Z\t\t\t\t\ttrue=true");
        index.add(key + "\tmod/Hooks\told\t(Lnet/minecraft/item/ItemStack;)Z\t");
        assertEquals("true=true", index.listed.get(key).get(0).answer());
        assertEquals("", index.listed.get(key).get(1).answer());
    }
}
