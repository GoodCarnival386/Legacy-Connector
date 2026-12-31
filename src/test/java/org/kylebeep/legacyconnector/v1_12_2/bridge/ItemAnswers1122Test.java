package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;
import net.minecraft.core.component.DataComponents;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122Item;

/** What 1.12.2 asked an item each time it needed it: its maximum per stack, its stack size, every tab it names. */
class ItemAnswers1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        EnchantmentRules1122Test.bootstrap();
    }

    /** A tool of 10 uses; the upgraded one has 100. */
    private static final class Upgraded extends Item {
        Upgraded() {
            setMaxStackSize(1);
            setMaxDamage(10);
        }

        @Override
        public int getMaxDamage(ItemStack stack) {
            stack.getItemDamage(); // many read the stack here
            return 100;
        }
    }

    /** An ItemBlock's stack is asked for its maximum too. */
    @Test
    void anItemBlocksStackWearsOutAtItsOwnMaximum() throws Exception {
        for (Item legacy : List.of(new Upgraded(), new Endless(10))) {
            var registry = org.kylebeep.legacyconnector.util.OpenItemRegistry.open();
            org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122BlockItem modern;
            try {
                modern = new org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122BlockItem(legacy, net.minecraft.world.level.block.Blocks.STONE,
                        new net.minecraft.world.item.Item.Properties().durability(11));
            } finally {
                registry.restore();
            }
            var stack = new net.minecraft.world.item.ItemStack(net.minecraft.core.Holder.direct(modern));
            boolean endless = legacy instanceof Endless;
            assertEquals(endless ? org.kylebeep.legacyconnector.core.LegacyDurability.UNBREAKING : 101, stack.getMaxDamage());
            stack.setDamageValue(50);
            assertEquals(50, stack.getDamageValue());
            if (!endless) continue; // wearing it out asks the enchantments of a running game
            stack.hurtAndBreak(60, (net.minecraft.server.level.ServerLevel) null, (net.minecraft.world.entity.LivingEntity) null, i -> org.junit.jupiter.api.Assertions.fail("broke"));
            assertEquals(50, stack.getDamageValue());
        }
    }

    private static Legacy1122Item host(Item item, net.minecraft.world.item.Item.Properties properties) throws Exception {
        var registry = org.kylebeep.legacyconnector.util.OpenItemRegistry.open();
        try {
            return new Legacy1122Item(item, 0, properties);
        } finally {
            registry.restore();
        }
    }

    @Test
    void aStackWearsOutAtItsOwnMaximum() throws Exception {
        var modern = host(new Upgraded(), ItemBridge1122.properties(new Upgraded()));
        var stack = new net.minecraft.world.item.ItemStack(net.minecraft.core.Holder.direct(modern));
        assertEquals(101, stack.getMaxDamage());
        stack.setDamageValue(50);
        assertEquals(50, stack.getDamageValue(), "it was held at the item's 10");
        assertTrue(ItemBridge1122.ownMaxDamage(new Upgraded()));
        assertFalse(ItemBridge1122.ownMaxDamage(new Item().setMaxDamage(10)));
    }

    /** A tool that never wears out: no maximum for its stacks. */
    private static final class Endless extends Item {
        Endless(int fixed) {
            setMaxStackSize(1);
            setMaxDamage(fixed);
        }

        @Override
        public boolean isDamageable() {
            return true;
        }

        @Override
        public int getMaxDamage(ItemStack stack) {
            return 0;
        }
    }

    /** 1.12.2's {@code ItemStack.isItemStackDamageable}: false when the item's maximum for the stack is not above 0, so nothing damages or breaks it. */
    @Test
    void aStackWithoutAMaximumNeverBreaks() throws Exception {
        for (int fixed : new int[] {10, 0}) {
            var modern = host(new Endless(fixed), ItemBridge1122.properties(new Endless(fixed)));
            var stack = new net.minecraft.world.item.ItemStack(net.minecraft.core.Holder.direct(modern));
            assertEquals(fixed == 0, ItemBridge1122.stackDurability(new Endless(fixed)));
            if (fixed == 0) {
                assertEquals(0, stack.getMaxDamage(), "no durability of today's kind either");
                // a script or another mod gives the stack one
                stack.set(DataComponents.MAX_DAMAGE, 10);
                stack.set(DataComponents.DAMAGE, 0);
            }
            assertTrue(stack.isDamageableItem());
            for (int amount : new int[] {0, 1, 500}) {
                boolean[] broke = {false};
                stack.hurtAndBreak(amount, (net.minecraft.server.level.ServerLevel) null, (net.minecraft.world.entity.LivingEntity) null, i -> broke[0] = true);
                assertFalse(broke[0], fixed + ", hit for " + amount);
                assertEquals(1, stack.getCount());
                assertEquals(0, stack.getDamageValue());
            }
            for (var pair : fixed == 0 ? List.<net.minecraft.world.item.ItemStack>of() : List.of(org.kylebeep.legacyconnector.core.RepairedPair.inTheGrid(stack.copy(), stack.copy()),
                    org.kylebeep.legacyconnector.core.RepairedPair.inTheGrindstone(stack.copy(), stack.copy()))) {
                assertFalse(pair.isEmpty());
                assertEquals(0, pair.get(DataComponents.DAMAGE), "two whole ones make a whole one");
            }
            stack.set(DataComponents.DAMAGE, 5);
            assertFalse(modern.isBarVisible(stack), "no bar for a stack that cannot be damaged");
        }
    }

    private static final class TwoTabs extends Item {
        TwoTabs() {
            setHasSubtypes(true);
            setCreativeTab(CreativeTabs.MISC);
        }

        @Override
        public CreativeTabs[] getCreativeTabs() {
            return new CreativeTabs[] {CreativeTabs.MISC, CreativeTabs.TOOLS};
        }

        @Override
        public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> items) {
            if (tab == CreativeTabs.MISC) items.add(new ItemStack(this, 1, 0));
            if (tab == CreativeTabs.TOOLS) items.add(new ItemStack(this, 1, 1));
        }
    }

    private static final class NamesOthers extends Item {
        NamesOthers() {
            setCreativeTab(CreativeTabs.COMBAT);
        }

        @Override
        public CreativeTabs[] getCreativeTabs() {
            return new CreativeTabs[] {CreativeTabs.REDSTONE, CreativeTabs.TRANSPORTATION};
        }

        @Override
        public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> items) {
            if (tab == CreativeTabs.REDSTONE) items.add(new ItemStack(this, 1, 0));
            if (tab == CreativeTabs.TRANSPORTATION) items.add(new ItemStack(this, 2, 0));
            if (tab == CreativeTabs.COMBAT) items.add(new ItemStack(this, 3, 0));
        }
    }

    @Test
    void anItemIsInItsOwnTabAndInEveryTabItNames() {
        var item = new NamesOthers();
        assertEquals(java.util.Set.of(CreativeTabs.REDSTONE, CreativeTabs.TRANSPORTATION, CreativeTabs.COMBAT), ItemBridge1122.tabsOf(item));
        var redstone = CreativeTabBridge1122.vanillaKey(CreativeTabs.REDSTONE.getTabLabel());
        assertEquals(redstone, CreativeTabBridge1122.vanillaKey(CreativeTabs.TRANSPORTATION.getTabLabel()), "one tab today");
        assertEquals(List.of(1, 2), CreativeTabBridge1122.listed(item, redstone).stream().map(ItemStack::getCount).toList());
        assertEquals(List.of(3), CreativeTabBridge1122.listed(item, net.minecraft.world.item.CreativeModeTabs.COMBAT).stream().map(ItemStack::getCount).toList());
        assertEquals(List.of(), CreativeTabBridge1122.listed(item, net.minecraft.world.item.CreativeModeTabs.INGREDIENTS));
    }

    @Test
    void subtypesOfASecondTabCount() {
        assertEquals(List.of(0, 1), ItemBridge1122.metas(new TwoTabs()));
        assertEquals(java.util.Set.of(CreativeTabs.MISC, CreativeTabs.TOOLS), ItemBridge1122.tabsOf(new TwoTabs()));
        Item none = new Item();
        assertEquals(java.util.Set.of(), ItemBridge1122.tabsOf(none), "no tab at all");
    }
}
