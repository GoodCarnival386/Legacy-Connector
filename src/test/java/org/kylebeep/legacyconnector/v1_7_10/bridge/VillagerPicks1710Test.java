package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.village.MerchantRecipe;
import legacyconnector.v1_7_10.net.minecraft.village.MerchantRecipeList;
import org.junit.jupiter.api.Test;

class VillagerPicks1710Test {
    private static MerchantRecipeList list(int size) {
        MerchantRecipeList list = new MerchantRecipeList();
        for (int i = 0; i < size; i++) list.add(new MerchantRecipe((ItemStack) null, (ItemStack) null));
        return list;
    }

    @Test
    void aModsProfessionMakesTwoOffersALevel() {
        var picked = VillagerBridge.picks(list(5), 0, new Random(1));
        assertEquals(2, picked.size());
        assertEquals(false, picked.get(0) == picked.get(1));
        assertEquals(1, VillagerBridge.picks(list(1), 0, new Random(1)).size());
        assertEquals(0, VillagerBridge.picks(list(0), 0, new Random(1)).size());
    }

    @Test
    void aVanillaProfessionGetsOneByTheListsShare() {
        Random random = new Random(1);
        int offers = 0;
        for (int i = 0; i < 4000; i++) offers += VillagerBridge.picks(list(2), 6, random).size();
        assertEquals(0.25, offers / 4000.0, 0.03);
        assertEquals(0, VillagerBridge.picks(list(0), 6, random).size());
    }
}
