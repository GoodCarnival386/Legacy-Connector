package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ModelResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraftforge.client.model.ModelLoader;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** {@code ItemModelMesher.getItemModel}: a model registered for the stack's metadata comes before the item's mesh definition (a lock drawn as a hammer, #311). */
class ItemModelOrder1122Test {
    @Test
    void theMetadatasOwnModelComesFirst() {
        GameForTests.boot();
        Item lock = new Item();
        lock.setHasSubtypes(true);
        lock.setRegistryName("testmod", "order_lock");
        ModelLoader.setCustomModelResourceLocation(lock, 0, new ModelResourceLocation("testmod:util", "type=lock"));
        var shared = new ModelResourceLocation("testmod:util", "util");
        assertEquals("testmod:util#type=lock", ModelLoader.mcc$location(new ItemStack(lock, 1, 0), s -> shared).toString());
        assertEquals("testmod:util#util", ModelLoader.mcc$location(new ItemStack(lock, 1, 3), s -> shared).toString(), "no model for this metadata");
        Item sword = new Item();
        sword.setMaxDamage(100);
        sword.setRegistryName("testmod", "order_sword");
        ModelLoader.setCustomModelResourceLocation(sword, 0, new ModelResourceLocation("testmod:sword", "inventory"));
        assertEquals("testmod:sword#inventory", ModelLoader.mcc$location(new ItemStack(sword, 1, 40), s -> shared).toString(), "durability is no metadata");
    }
}
