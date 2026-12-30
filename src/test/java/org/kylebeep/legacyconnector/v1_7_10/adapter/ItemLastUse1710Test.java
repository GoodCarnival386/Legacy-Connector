package org.kylebeep.legacyconnector.v1_7_10.adapter;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Constructor;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A 1.7.10 item of maximum 10 lasts 11 uses, whether the mod's {@code damageItem} or the game's own wear takes them. */
class ItemLastUse1710Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    static class Charged extends Item {
        @Override
        public int getMaxDamage(ItemStack stack) {
            return 30;
        }
    }

    private static net.minecraft.world.item.ItemStack modern(int legacyMax) {
        var modern = new net.minecraft.world.item.ItemStack(Items.IRON_PICKAXE);
        modern.set(DataComponents.MAX_DAMAGE, org.kylebeep.legacyconnector.core.LegacyDurability.modern(legacyMax));
        return modern;
    }

    private static ItemStack legacy(net.minecraft.world.item.ItemStack modern, Item item) throws Exception {
        Constructor<ItemStack> constructor = ItemStack.class.getDeclaredConstructor(net.minecraft.world.item.ItemStack.class, Item.class);
        constructor.setAccessible(true);
        return constructor.newInstance(modern, item);
    }

    /**
     * The mod's {@code damageItem} breaks once the damage passes the maximum, the game's own wear once it reaches the modern one: the same use,
     * the 11th, when the modern maximum is one more. (Neither call runs here: both ask the enchantments of a running game.)
     */
    @Test
    void theModStoresTheDamageOfTheLastUseAndStillReadsItsOwnMaximum() throws Exception {
        var modern = modern(10);
        ItemStack stack = legacy(modern, new Item().setMaxStackSize(1).setMaxDamage(10));
        assertEquals(11, modern.getMaxDamage()); // where the game's own wear ends the stack
        assertEquals(10, stack.getMaxDamage());
        stack.setItemDamage(10);
        assertEquals(10, stack.getItemDamage()); // worn to the maximum and still there
        stack.setItemDamage(11);
        assertEquals(11, stack.getItemDamage()); // past it: damageItem breaks here
    }

    @Test
    void theBarRunsFromFullToEmptyOverTheModsMaximum() throws Exception {
        Item item = new Item().setMaxStackSize(1).setMaxDamage(10);
        var modern = modern(10);
        assertEquals(13, ItemCallbacks.barWidth(item, modern));
        modern.setDamageValue(10);
        assertEquals(0, ItemCallbacks.barWidth(item, modern));
    }

    @Test
    void anItemWithAMaximumOnlyOnItsStacksWears() throws Exception {
        ItemStack stack = legacy(modern(30), new Charged().setMaxStackSize(1));
        org.junit.jupiter.api.Assertions.assertTrue(stack.isItemStackDamageable());
    }

    @Test
    void aMaximumThatDependsOnTheStackReachesTheModernStack() {
        Item item = new Charged().setMaxStackSize(1).setMaxDamage(10);
        assertEquals(31, ItemCallbacks.maxDamage(item, modern(10), 11));
        assertEquals(11, ItemCallbacks.maxDamage(new Item().setMaxDamage(10), modern(10), 11));
    }

    /** A tool of 10 uses whose stacks have no maximum. */
    private static final class Endless extends Item {
        Endless() {
            setMaxStackSize(1);
            setMaxDamage(10);
        }

        @Override
        public int getMaxDamage(ItemStack stack) {
            return 0;
        }
    }

    /** 1.7.10's {@code isItemStackDamageable}: false when the item's maximum for the stack is not above 0, so nothing damages or breaks it. */
    @Test
    void aStackWithoutAMaximumNeverBreaks() throws Exception {
        var registry = org.kylebeep.legacyconnector.util.OpenItemRegistry.open();
        LegacyItemAdapter host;
        try {
            host = new LegacyItemAdapter(new Endless(), 0, new net.minecraft.world.item.Item.Properties().durability(11));
        } finally {
            registry.restore();
        }
        var stack = new net.minecraft.world.item.ItemStack(net.minecraft.core.Holder.direct(host));
        org.junit.jupiter.api.Assertions.assertTrue(stack.isDamageableItem());
        for (int amount : new int[] {0, 1, 500}) {
            boolean[] broke = {false};
            stack.hurtAndBreak(amount, (net.minecraft.server.level.ServerLevel) null, (net.minecraft.world.entity.LivingEntity) null, i -> broke[0] = true);
            org.junit.jupiter.api.Assertions.assertFalse(broke[0], "hit for " + amount);
            assertEquals(1, stack.getCount());
            assertEquals(0, stack.getDamageValue());
        }
        for (var pair : java.util.List.of(org.kylebeep.legacyconnector.core.RepairedPair.inTheGrid(stack.copy(), stack.copy()),
                org.kylebeep.legacyconnector.core.RepairedPair.inTheGrindstone(stack.copy(), stack.copy()))) {
            org.junit.jupiter.api.Assertions.assertFalse(pair.isEmpty());
            assertEquals(0, pair.get(DataComponents.DAMAGE), "two whole ones make a whole one");
        }
    }
}
