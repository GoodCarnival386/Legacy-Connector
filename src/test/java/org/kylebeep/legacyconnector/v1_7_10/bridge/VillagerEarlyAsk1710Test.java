package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import java.util.Random;
import legacyconnector.v1_7_10.cpw.mods.fml.common.registry.VillagerRegistry;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.village.MerchantRecipe;
import org.junit.jupiter.api.Test;

class VillagerEarlyAsk1710Test {
    @Test
    void aHandlerThatNeedsTheWorldIsAskedPerVillager() {
        boolean[] loaded = {false};
        VillagerRegistry.IVillageTradeHandler plain = (villager, list, random) -> list.add(new MerchantRecipe((ItemStack) null, (ItemStack) null));
        VillagerRegistry.IVillageTradeHandler late = (villager, list, random) -> {
            list.add(new MerchantRecipe((ItemStack) null, (ItemStack) null));
            if (!loaded[0]) throw new NullPointerException("filled on world load");
        };
        var handlers = List.of(plain, late);
        assertEquals(1, VillagerBridge.askEarly(handlers, null, new Random(1)).size()); // nothing of the failed handler stays
        loaded[0] = true;
        assertNotNull(VillagerBridge.pickPerVillager(handlers, null, new Random(1)));
        assertNull(VillagerBridge.pickPerVillager(List.of(plain), null, new Random(1))); // the pool holds its trades already
    }
}
