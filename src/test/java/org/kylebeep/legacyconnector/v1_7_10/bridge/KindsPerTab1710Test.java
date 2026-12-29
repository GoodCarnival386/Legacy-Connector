package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Set;
import legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.data.CompatComponents;
import org.kylebeep.legacyconnector.util.OpenItemRegistry;

/** An item that lists other subtypes for each of its creative tabs has a modern item for every one of them. */
@org.junit.jupiter.api.extension.ExtendWith(org.kylebeep.legacyconnector.NumberTablesReset.class)
class KindsPerTab1710Test {
    static class Tab extends CreativeTabs {
        Tab(String label) { super(label); }
        @Override public Item getTabIconItem() { return Items.apple; }
    }

    private static CreativeTabs core, fishery, unused;
    private static OpenItemRegistry items;

    /** Lists by tab, as Mariculture's materials do: 2 for one tab, the rest for another, nothing for its own. */
    static class PerTab extends Item {
        PerTab(CreativeTabs own) {
            setHasSubtypes(true);
            setCreativeTab(own);
        }
        @Override public CreativeTabs[] getCreativeTabs() { return new CreativeTabs[] {core, fishery}; }
        @Override public String getUnlocalizedName(ItemStack stack) { return "item.pertab." + stack.getItemDamage(); }
        @Override @SuppressWarnings({"rawtypes", "unchecked"})
        public void getSubItems(Item item, CreativeTabs tab, List list) {
            for (int meta = 0; meta < 5; meta++) if (tab == (meta == 2 ? fishery : core)) list.add(new ItemStack(item, 1, meta));
        }
    }

    /** One tab's answer fails, the other's does not. */
    static class HalfFails extends PerTab {
        HalfFails() { super(unused); }
        @Override @SuppressWarnings("rawtypes")
        public void getSubItems(Item item, CreativeTabs tab, List list) {
            if (tab == fishery) throw new IllegalStateException("not filled yet");
            super.getSubItems(item, tab, list);
        }
    }

    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
        items = OpenItemRegistry.open();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
        core = new Tab("pertab_core");
        fishery = new Tab("pertab_fishery");
        unused = new Tab("pertab_unused");
    }

    @AfterAll
    static void close() throws Exception {
        if (items != null) items.restore();
    }

    @Test
    void everyTabIsAsked() {
        Item item = new PerTab(unused);
        ItemStack early = new ItemStack(item, 1, 3); // made before the item is registered, as a saved or shared stack
        ItemBridge.register(item, "per_tab", "pertabmod");
        assertEquals(Set.of(0, 1, 2, 3, 4), item.mcc$variants.keySet());
        for (int meta = 0; meta < 5; meta++) {
            var modern = ItemBridge.toModern(item, 1, meta);
            assertSame(item.mcc$variants.get(meta), modern.getItem());
            assertNull(modern.get(CompatComponents.legacyMeta()));
            if (meta > 0) assertNotSame(item.mcc$variants.get(0), modern.getItem());
        }
        assertSame(item.mcc$variants.get(3), ItemBridge.upgradeVariant(item, early.mcc$modern()).getItem());
    }

    @Test
    void oneFailingTabDoesNotHideTheOthers() {
        Item item = new HalfFails();
        ItemBridge.register(item, "half_fails", "pertabmod");
        assertEquals(Set.of(0, 1, 2, 3, 4), item.mcc$variants.keySet()); // 2 is the named gap between listed ones
    }

    @Test
    void anItemWithOneTabIsAskedOnce() {
        int[] asked = {0};
        Item item = new Item() {
            @Override @SuppressWarnings({"rawtypes", "unchecked"})
            public void getSubItems(Item i, CreativeTabs tab, List list) {
                asked[0]++;
                super.getSubItems(i, tab, list);
            }
        };
        item.setCreativeTab(core);
        ItemBridge.listKinds(item, new java.util.ArrayList<>());
        assertEquals(1, asked[0]);
    }
}
