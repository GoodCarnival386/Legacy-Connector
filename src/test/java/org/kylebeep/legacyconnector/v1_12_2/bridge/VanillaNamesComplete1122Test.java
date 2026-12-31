package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Every block and item 1.12.2 had is something today, and block and item lead to each other. What is air here is null for mods of 1.8 to 1.10.2. */
class VanillaNamesComplete1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** The second names asked for here are entries of the registry, which the tests of the numbers count. */
    @AfterAll
    static void forget() {
        for (String name : VanillaNumbers1122.BLOCKS.keySet()) {
            if (VanillaNumbers1122.ITEMS.containsKey(name)) continue;
            Item item = Registries1122.ITEMS.remove(new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("minecraft", name));
            if (item != null) Registries1122.ITEMS.registerVanilla(item);
        }
    }

    @Test
    void noNameIsAir() {
        List<String> air = new ArrayList<>();
        for (String name : VanillaNumbers1122.ITEMS.keySet()) {
            Item item = Item.getByNameOrId("minecraft:" + name);
            if (!name.equals("air") && (item == null || item == Items.AIR || Stacks1122.toModern(new ItemStack(item)).isEmpty())) air.add("item " + name);
        }
        for (String name : VanillaNumbers1122.BLOCKS.keySet()) {
            Block block = Block.getBlockFromName("minecraft:" + name);
            if (!name.equals("air") && (block == null || block == Blocks.AIR)) air.add("block " + name);
        }
        assertEquals(List.of(), air);
    }

    @Test
    void noConstantIsAir() throws IllegalAccessException {
        List<String> air = new ArrayList<>();
        for (Class<?> c : new Class<?>[] {Blocks.class, Items.class}) {
            for (var f : c.getFields()) {
                Object v = f.get(null);
                if (!f.getName().equals("AIR") && (v == null || v == Blocks.AIR || v == Items.AIR)) air.add(f.getName());
            }
        }
        assertEquals(List.of(), air);
    }

    private static void pair(Block block, String name) {
        Item item = Item.getItemFromBlock(block);
        assertEquals("minecraft:" + name, String.valueOf(item.getRegistryName()));
        assertEquals("minecraft:" + name, String.valueOf(Item.REGISTRY.getNameForObject(item)));
        assertSame(block, Block.getBlockFromItem(item), name);
    }

    @Test
    void theItemIsTheOneOfTheBlockThatHadOne() {
        // asked for first, as a mod may do
        for (Block without : new Block[] {Blocks.DOUBLE_STONE_SLAB, Blocks.DOUBLE_STONE_SLAB2, Blocks.DOUBLE_WOODEN_SLAB, Blocks.PURPUR_DOUBLE_SLAB,
                Blocks.LIT_REDSTONE_LAMP, Blocks.LIT_REDSTONE_ORE, Blocks.LIT_FURNACE, Blocks.UNLIT_REDSTONE_TORCH, Blocks.DAYLIGHT_DETECTOR_INVERTED}) {
            assertSame(Items.AIR, Item.getItemFromBlock(without), "Item.registerItems gave it none"); // and none of the items below is taken by it
            ItemBridge1122.itemOf(without); // the layer itself asks for the modern one
        }
        pair(Blocks.STONE_SLAB, "stone_slab");
        pair(Blocks.STONE_SLAB2, "stone_slab2");
        pair(Blocks.WOODEN_SLAB, "wooden_slab");
        pair(Blocks.PURPUR_SLAB, "purpur_slab");
        pair(Blocks.REDSTONE_LAMP, "redstone_lamp");
        pair(Blocks.REDSTONE_ORE, "redstone_ore");
        pair(Blocks.FURNACE, "furnace");
        pair(Blocks.REDSTONE_TORCH, "redstone_torch");
        pair(Blocks.DAYLIGHT_DETECTOR, "daylight_detector");
        pair(Blocks.TALLGRASS, "tallgrass");
    }

    @Test
    void everyBlockItemLeadsBack() {
        List<String> wrong = new ArrayList<>();
        for (String name : VanillaNumbers1122.BLOCKS.keySet()) {
            if (!VanillaNumbers1122.ITEMS.containsKey(name) || name.equals("air")) continue;
            Block block = Block.getBlockFromName("minecraft:" + name);
            Item item = Item.getItemFromBlock(block);
            if (item instanceof legacyconnector.v1_12_2.net.minecraft.item.ItemBlock ib && ib.getBlock() != block) wrong.add(name + " -> " + ib.getBlock().getRegistryName());
        }
        assertEquals(List.of(), wrong);
    }
}
