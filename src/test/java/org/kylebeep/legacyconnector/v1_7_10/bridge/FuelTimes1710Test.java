package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntityFurnace;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.data.TestComponents;

/** 1.7.10's furnace asked its own table first and the mods' fuel handlers last. */
class FuelTimes1710Test {
    @BeforeAll
    static void game() throws Exception {
        GameForTests.boot();
        TestComponents.bindLegacyMeta();
        FuelBridge.register(stack -> {
            Item item = ItemStack.mcc$toModern(stack).getItem();
            return item == Items.BLAZE_POWDER ? 1234 : item == Items.BLAZE_ROD ? 4321 : 0;
        });
    }

    private static net.minecraft.world.item.ItemStack stack(Item item) {
        return new net.minecraft.world.item.ItemStack(item);
    }

    @Test
    void aHandlerIsHeardWhileModsLoad() {
        assertEquals(1234, TileEntityFurnace.getItemBurnTime(ItemStack.mcc$wrap(stack(Items.BLAZE_POWDER))));
    }

    @Test
    void theTableComesFirst() {
        assertEquals(2400, TileEntityFurnace.getItemBurnTime(ItemStack.mcc$wrap(stack(Items.BLAZE_ROD))));
        assertEquals(2400, FuelBridge.withHandlers(stack(Items.BLAZE_ROD), 2400));
    }
}
