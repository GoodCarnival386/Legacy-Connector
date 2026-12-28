package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Late subtypes are asked for in the order their items were registered: the first of several with one name gets it, the same one in every game folder. */
class LateSubtypeOrder1710Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void listedItemsKeepTheOrderOfRegistration() {
        ItemBridge.LISTED_AT_REGISTRATION.clear();
        List<Item> registered = new ArrayList<>();
        try {
            for (int i = 0; i < 200; i++) {
                Item item = new Item();
                registered.add(item);
                ItemBridge.LISTED_AT_REGISTRATION.computeIfAbsent(item, k -> new TreeSet<>()).add(i);
            }
            ItemBridge.LISTED_AT_REGISTRATION.get(registered.get(3)).add(1000); // asked again: keeps its place
            List<Item> walked = new ArrayList<>(ItemBridge.LISTED_AT_REGISTRATION.keySet());
            assertEquals(registered.size(), walked.size());
            for (int i = 0; i < walked.size(); i++) assertSame(registered.get(i), walked.get(i), "place " + i);
        } finally {
            ItemBridge.LISTED_AT_REGISTRATION.clear();
        }
    }
}
