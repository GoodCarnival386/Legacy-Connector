package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.util.OpenItemRegistry;

/** Two legacy blocks or items whose names differ only in what a modern id cannot say both exist, and the first keeps the id. */
@org.junit.jupiter.api.extension.ExtendWith(org.kylebeep.legacyconnector.NumberTablesReset.class)
class SameModernId1710Test {
    static class Rock extends Block {
        Rock(String name) {
            super(Material.rock);
            setBlockName(name);
        }
    }

    static class Kinds extends Item {
        private final int kinds;

        Kinds(int kinds) {
            this.kinds = kinds;
            setHasSubtypes(true);
        }

        @Override
        @SuppressWarnings({"rawtypes", "unchecked"})
        public void getSubItems(Item item, CreativeTabs tab, List list) {
            for (int meta = 0; meta < kinds; meta++) list.add(new ItemStack(item, 1, meta));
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

    private static String id(Item item, int meta) {
        var modern = ItemBridge.toModern(item, 1, meta).getItem();
        assertSame(item.mcc$variants.get(meta), modern, "the item's stacks are its own modern item");
        return BuiltInRegistries.ITEM.getKey(modern).toString();
    }

    private static String id(Block block) {
        return BuiltInRegistries.BLOCK.getKey((net.minecraft.world.level.block.Block) block.mcc$modern).toString();
    }

    @Test
    void itemsThatDifferOnlyInCaseBothExist() {
        Item first = new Item(), second = new Item(), third = new Item();
        ItemBridge.register(first, "Gear", "sameid");
        ItemBridge.register(second, "gear", "sameid");
        ItemBridge.register(third, "GEAR", "sameid");
        assertEquals("sameid:gear", id(first, 0));
        assertEquals("sameid:gear_lc2", id(second, 0));
        assertEquals("sameid:gear_lc3", id(third, 0));
    }

    @Test
    void theSameNameTwiceKeepsTheFirst() {
        Item first = new Item(), second = new Item();
        ItemBridge.register(first, "cog", "sameid");
        ItemBridge.register(second, "cog", "sameid");
        assertSame(first.mcc$variants.get(0), second.mcc$variants.get(0));
    }

    /** The second item's numbered kinds had ids of their own before: they keep them, and the kind that had none takes the next free one. */
    @Test
    void theOtherKindsKeepTheirNumbers() {
        Item first = new Item(), second = new Kinds(3);
        ItemBridge.register(first, "Dust", "sameid");
        ItemBridge.register(second, "dust", "sameid");
        assertEquals("sameid:dust", id(first, 0));
        assertEquals("sameid:dust_1", id(second, 1));
        assertEquals("sameid:dust_2", id(second, 2));
        assertEquals("sameid:dust_lc2", id(second, 0));
    }

    @Test
    void blocksThatDifferOnlyInCaseBothExist() {
        Block first = new Rock("seam"), second = new Rock("Seam");
        BlockBridge.register(first, legacyconnector.v1_7_10.net.minecraft.item.ItemBlock.class, "seam", "sameid", new Object[0]);
        BlockBridge.register(second, legacyconnector.v1_7_10.net.minecraft.item.ItemBlock.class, "Seam", "sameid", new Object[0]);
        assertEquals("sameid:seam", id(first));
        assertEquals("sameid:seam_lc2", id(second));
        for (Block b : new Block[] {first, second}) {
            var modern = (net.minecraft.world.level.block.Block) b.mcc$modern;
            var item = BuiltInRegistries.ITEM.get(BuiltInRegistries.BLOCK.getKey(modern)); // under the block's id
            assertSame(modern, ((net.minecraft.world.item.BlockItem) item).getBlock(), id(b));
        }
        assertSame(first, BlockBridge.byName("sameid:seam"));
        assertSame(second, BlockBridge.byName("sameid:Seam"));
    }

    @Test
    void theSameBlockNameTwiceKeepsTheFirst() {
        Block first = new Rock("vein"), second = new Rock("vein");
        BlockBridge.register(first, null, "vein", "sameid", new Object[0]);
        BlockBridge.register(second, null, "vein", "sameid", new Object[0]);
        assertSame(first.mcc$modern, second.mcc$modern);
    }

    /** An item named like a block but for its case: the block keeps the block id, and its item gets an item id of its own. */
    @Test
    void anItemAndABlockThatDifferOnlyInCaseBothHaveAnItem() {
        Item paper = new Item();
        Block desk = new Rock("desk");
        ItemBridge.register(paper, "Desk", "sameid");
        BlockBridge.register(desk, legacyconnector.v1_7_10.net.minecraft.item.ItemBlock.class, "desk", "sameid", new Object[0]);
        assertEquals("sameid:desk", id(paper, 0));
        assertEquals("sameid:desk", id(desk));
        var item = ((net.minecraft.world.level.block.Block) desk.mcc$modern).asItem();
        assertNotSame(paper.mcc$variants.get(0), item);
        assertEquals("sameid:desk_lc2", BuiltInRegistries.ITEM.getKey(item).toString());
    }
}
