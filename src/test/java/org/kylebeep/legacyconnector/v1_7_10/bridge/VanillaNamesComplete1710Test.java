package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Every block and item 1.7.10 had is there, and a block's item places that block. */
class VanillaNamesComplete1710Test {
    /** The blocks the game made no item for ({@code Item.registerItems}). */
    private static final Set<String> NO_ITEM = Set.of("air", "brewing_stand", "bed", "nether_wart", "cauldron", "flower_pot", "wheat", "reeds", "cake", "skull",
            "piston_head", "piston_extension", "lit_redstone_ore", "powered_repeater", "pumpkin_stem", "standing_sign", "powered_comparator", "tripwire",
            "lit_redstone_lamp", "melon_stem", "unlit_redstone_torch", "unpowered_comparator", "redstone_wire", "wall_sign", "unpowered_repeater", "iron_door",
            "wooden_door", "fire", "portal", "end_portal", "water", "flowing_water", "lava", "flowing_lava", "carrots", "potatoes", "cocoa");

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void noConstantIsMissing() throws Exception {
        List<String> wrong = new ArrayList<>();
        for (var f : Blocks.class.getFields()) {
            if (f.getType().isAssignableFrom(Block.class) || Block.class.isAssignableFrom(f.getType())) {
                Object b = f.get(null);
                if (b == null || b == Blocks.air && !f.getName().equals("air")) wrong.add("block " + f.getName());
            }
        }
        for (var f : Items.class.getFields()) if (Item.class.isAssignableFrom(f.getType()) && f.get(null) == null) wrong.add("item " + f.getName());
        assertEquals(List.of(), wrong);
    }

    @Test
    void aBlocksItemPlacesIt() throws Exception {
        List<String> wrong = new ArrayList<>();
        for (var f : Blocks.class.getFields()) {
            if (!Block.class.isAssignableFrom(f.getType()) || NO_ITEM.contains(f.getName())) continue;
            Block block = (Block) f.get(null);
            Item item = Item.getItemFromBlock(block);
            Block back = item == null ? null : Block.getBlockFromItem(item);
            if (back != block) wrong.add(f.getName() + " -> " + (item == null ? null : Item.itemRegistry.getNameForObject(item)) + " -> " + (back == null ? null : Block.blockRegistry.getNameForObject(back)));
        }
        assertEquals(List.of(), wrong);
    }
}
