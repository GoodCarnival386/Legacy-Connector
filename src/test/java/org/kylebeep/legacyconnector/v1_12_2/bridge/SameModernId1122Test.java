package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.util.OpenItemRegistry;

/** Two legacy items whose names, or whose subtype numbers, make one modern id both exist, and the first keeps the id. */
class SameModernId1122Test {
    static class Kinds extends Item {
        private final int kinds;

        Kinds(int kinds) {
            this.kinds = kinds;
            setHasSubtypes(true);
        }

        @Override
        public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> list) {
            for (int meta = 0; meta < kinds; meta++) list.add(new ItemStack(this, 1, meta));
        }
    }

    private static OpenItemRegistry items;
    private static boolean blocksWereFrozen;

    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
        items = OpenItemRegistry.open();
        var blocks = (MappedRegistry<net.minecraft.world.level.block.Block>) BuiltInRegistries.BLOCK;
        blocksWereFrozen = blocks.unregisteredIntrusiveHolders == null;
        blocks.unfreeze();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @AfterAll
    static void close() throws Exception {
        var blocks = (MappedRegistry<net.minecraft.world.level.block.Block>) BuiltInRegistries.BLOCK;
        if (blocksWereFrozen) {
            blocks.unregisteredIntrusiveHolders.clear();
            blocks.freeze();
        }
        if (items != null) items.restore();
    }

    private static <T extends Item> T register(T item, String path) {
        item.setRegistryName(new ResourceLocation("sameid1122", path));
        Registries1122.ITEMS.register(item);
        return item;
    }

    private static String id(Item item, int meta) {
        var modern = ItemBridge1122.modern(item, meta);
        assertSame(modern, ItemBridge1122.variants(item).get(meta), "the item has its own modern item");
        return BuiltInRegistries.ITEM.getKey(modern).toString();
    }

    /** {@code a/b} and {@code a_b} are two names in 1.12 and one path here. */
    @Test
    void itemsWhoseNamesMakeOnePathBothExist() {
        Item first = register(new Item(), "gear/small"), second = register(new Item(), "gear_small");
        assertEquals("sameid1122:gear_small", id(first, 0));
        assertEquals("sameid1122:gear_small_lc2", id(second, 0));
    }

    @Test
    void anItemNamedLikeAnEarlierSubtypeGetsItsOwnId() {
        Item kinds = register(new Kinds(2), "cell"), named = register(new Item(), "cell_1");
        assertEquals("sameid1122:cell_1", id(kinds, 1));
        assertEquals("sameid1122:cell_1_lc2", id(named, 0));
    }

    /** The second item's numbered kinds had ids of their own before: they keep them, and the kind that had none takes the next free one. */
    @Test
    void theOtherKindsKeepTheirNumbers() {
        Item first = register(new Item(), "dust/fine"), second = register(new Kinds(3), "dust_fine");
        assertEquals("sameid1122:dust_fine", id(first, 0));
        assertEquals("sameid1122:dust_fine_1", id(second, 1));
        assertEquals("sameid1122:dust_fine_2", id(second, 2));
        assertEquals("sameid1122:dust_fine_lc2", id(second, 0));
    }

    @Test
    void anIdThatABlockHasIsNotHandedToTheSecondItem() {
        net.minecraft.core.Registry.register(BuiltInRegistries.BLOCK, net.minecraft.resources.ResourceLocation.parse("sameid1122:ore_x_lc2"),
                new net.minecraft.world.level.block.Block(net.minecraft.world.level.block.state.BlockBehaviour.Properties.of()));
        register(new Item(), "ore/x");
        Item second = register(new Item(), "ore_x");
        assertEquals("sameid1122:ore_x_lc3", id(second, 0));
    }
}
