package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.netty.buffer.Unpooled;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.network.PacketBuffer;
import legacyconnector.v1_7_10.net.minecraft.village.MerchantRecipe;
import legacyconnector.v1_7_10.net.minecraft.village.MerchantRecipeList;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The trades of a mod's trader on their way to the client. */
class TradeList1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @SuppressWarnings("unchecked")
    @Test
    void theTradesArriveAsTheyWere() throws java.io.IOException {
        MerchantRecipeList list = new MerchantRecipeList();
        list.add(new MerchantRecipe(new ItemStack(Items.emerald, 3), null, new ItemStack(Items.apple, 2)));
        MerchantRecipe used = new MerchantRecipe(new ItemStack(Items.emerald, 1), new ItemStack(Items.stick, 4), new ItemStack(Items.bread, 1));
        used.func_82785_h();
        list.add(used);
        PacketBuffer buffer = new PacketBuffer(Unpooled.buffer());
        list.func_151391_a(buffer);
        MerchantRecipeList read = MerchantRecipeList.func_151390_b(buffer);
        assertEquals(0, buffer.readableBytes());
        assertEquals(2, read.size());
        MerchantRecipe first = (MerchantRecipe) read.get(0), second = (MerchantRecipe) read.get(1);
        assertEquals(3, ItemStack.mcc$get$stackSize(first.getItemToBuy()));
        assertNull(first.getSecondItemToBuy());
        assertEquals(2, ItemStack.mcc$get$stackSize(first.getItemToSell()));
        assertFalse(first.isRecipeDisabled());
        assertEquals(4, ItemStack.mcc$get$stackSize(second.getSecondItemToBuy()));
        assertTrue(second.isRecipeDisabled());
    }
}
