package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemFishFood;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.data.CompatComponents;
import org.kylebeep.legacyconnector.core.swap.SwapLists;
import org.kylebeep.legacyconnector.util.OpenItemRegistry;
import testmod1710.SwappedFish;

/** A coremod had the game make one of its items as a mod's class: that object is the item, and the kinds it adds have modern items of their own. */
@org.junit.jupiter.api.extension.ExtendWith(org.kylebeep.legacyconnector.NumberTablesReset.class)
class VanillaItemSwaps1710Test {
    private static OpenItemRegistry items;

    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
        items = OpenItemRegistry.open();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
        SwapLists.read("1.7.10", "item\tnet/minecraft/item/ItemFishFood\ttestmod1710/SwappedFish\tfish\t(Z)V 0",
                "item\tnet/minecraft/item/ItemFood\ttestmod1710/NoSuchClass\tapple\t()V");
    }

    @AfterAll
    static void close() throws Exception {
        VanillaItemSwaps.made().clear();
        if (items != null) items.restore();
    }

    @Test
    void theModsObjectIsTheItemAndItsKindsHaveItems() {
        Item plain = new ItemFishFood(new VanillaInfo("minecraft:fish", 349, null));
        Item fish = VanillaItemSwaps.of("minecraft:fish", Item.class, plain);
        assertTrue(fish instanceof SwappedFish);
        assertFalse(((SwappedFish) fish).cooked);
        assertSame(plain.mcc$vanilla, fish.mcc$vanilla);
        assertTrue(fish.getHasSubtypes());

        ItemStack early = new ItemStack(fish, 3, 7); // a recipe's result, made in the mod's init
        assertSame(Items.COD, early.mcc$modern().getItem());
        ItemBridge.registerExtraKinds(fish, "fish");
        assertEquals(java.util.Set.of(4, 7), new java.util.HashSet<>(java.util.stream.Stream.of(4, 7).filter(fish.mcc$variants::containsKey).toList()));
        for (int meta = 0; meta < 4; meta++) assertFalse(fish.mcc$variants.containsKey(meta));
        assertSame(Items.SALMON, ItemBridge.toModern(fish, 1, 1).getItem());
        assertSame(Items.PUFFERFISH, ItemBridge.toModern(fish, 1, 3).getItem());
        var four = ItemBridge.toModern(fish, 1, 4);
        assertNotSame(Items.COD, four.getItem());
        assertNotSame(four.getItem(), ItemBridge.toModern(fish, 1, 7).getItem());
        assertNull(four.get(CompatComponents.legacyMeta()));
        assertSame(fish, ItemBridge.legacyItemOf(four));
        assertEquals(4, ItemBridge.legacyDamage(fish, four));
        var upgraded = ItemBridge.upgradeVariant(fish, early.mcc$modern());
        assertSame(fish.mcc$variants.get(7), upgraded.getItem());
        assertEquals(3, upgraded.getCount());
        assertEquals(List.of(0, 1, 2, 3), ItemBridge.vanillaKinds(fish));
    }

    @Test
    void aClassThatCannotBeMadeLeavesThePlainItem() {
        Item plain = new Item(new VanillaInfo("minecraft:apple", 260, null));
        assertSame(plain, VanillaItemSwaps.of("minecraft:apple", Item.class, plain));
        assertSame(plain, VanillaItemSwaps.of("minecraft:stick", Item.class, plain));
    }
}
