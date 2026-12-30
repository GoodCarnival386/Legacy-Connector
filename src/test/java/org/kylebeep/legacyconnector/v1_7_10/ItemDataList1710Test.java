package org.kylebeep.legacyconnector.v1_7_10;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.cpw.mods.fml.common.LoadController;
import legacyconnector.v1_7_10.cpw.mods.fml.common.registry.GameData;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemBlock;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.NumberTablesReset;
import org.kylebeep.legacyconnector.core.LegacyModRecord;
import org.kylebeep.legacyconnector.core.LegacyMods;
import org.kylebeep.legacyconnector.v1_7_10.bridge.BlockBridge;
import org.kylebeep.legacyconnector.v1_7_10.bridge.ItemBridge;

/** The list of names and numbers that was saved with a world: a block's name starts with character 1, an item's with character 2. */
@ExtendWith(NumberTablesReset.class)
class ItemDataList1710Test {
    private static final char BLOCK = 1, ITEM = 2;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        for (var r : List.of(BuiltInRegistries.BLOCK, BuiltInRegistries.ITEM)) ((MappedRegistry<?>) r).unfreeze();
    }

    private static final class Rock extends Block {
        Rock() {
            super(Material.rock);
            setBlockName("listedOre");
        }
    }

    @SuppressWarnings("unchecked")
    private static <T> T field(String name) throws Exception {
        var f = LegacyMods.class.getDeclaredField(name);
        f.setAccessible(true);
        return (T) f.get(null);
    }

    @Test
    void namesAreMarkedAndCarryTheirNumbers() throws Exception {
        JsonObject meta = new JsonObject();
        meta.addProperty("modernId", "listedmod");
        meta.addProperty("version", "1.0");
        var mod = new LegacyModRecord("1.7.10", "ListedMod", "legacyconnector_extra.listed.Main", null, null, meta);
        ItemDataList1710Test.<List<LegacyModRecord>>field("MODS").add(mod);
        ItemDataList1710Test.<Map<String, LegacyModRecord>>field("BY_LEGACY_ID").put("listedmod", mod);
        try {
            LoadController.mcc$setActive(new LegacyModContainer1710(mod));
            Block ore = new Rock();
            BlockBridge.register(ore, ItemBlock.class, "listedOre", null, new Object[0]);
            Item rod = new Item().setUnlocalizedName("listedRod");
            ItemBridge.register(rod, "listedRod", null);
            LoadController.mcc$setActive(null);

            GameData.GameDataSnapshot snapshot = GameData.buildItemDataList();
            Map<String, Integer> ids = snapshot.idMap;
            Integer oreId = Block.getIdFromBlock(ore);
            assertEquals(oreId, ids.get(BLOCK + "ListedMod:listedOre"));
            assertEquals(oreId, ids.get(ITEM + "ListedMod:listedOre"), "a block's item has the block's number");
            assertEquals(Integer.valueOf(Item.getIdFromItem(rod)), ids.get(ITEM + "ListedMod:listedRod"));
            assertTrue(!ids.containsKey(BLOCK + "ListedMod:listedRod"), "an item is no block");
            assertTrue(!ids.containsKey("ListedMod:listedOre"), "no name without its mark");
            assertEquals(Integer.valueOf(1), ids.get(BLOCK + "minecraft:stone"));
            assertEquals(Integer.valueOf(280), ids.get(ITEM + "minecraft:stick"));
            assertTrue(snapshot.blockSubstitutions.isEmpty());
            assertTrue(snapshot.itemSubstitutions.isEmpty());

            var copy = new GameData.GameDataSnapshot(ids, snapshot.blockSubstitutions, snapshot.itemSubstitutions);
            assertSame(ids, copy.idMap);
            assertSame(snapshot.blockSubstitutions, copy.blockSubstitutions);
            assertSame(snapshot.itemSubstitutions, copy.itemSubstitutions);

            Item oreItem = Item.getItemFromBlock(ore);
            int start = Item.getIdFromItem(oreItem), own = oreItem.mcc$registeredIdPlusOne - 1;
            assertSame(oreItem, Item.getItemById(start));
            assertSame(oreItem, Item.getItemById(own), "what was saved before the item had its block's number");
            List<legacyconnector.v1_7_10.cpw.mods.fml.common.event.FMLModIdMappingEvent> events = new java.util.ArrayList<>();
            var lane = new org.kylebeep.legacyconnector.v1_7_10.bridge.Numbers1710(events::add);
            var saved = Map.of("block", new org.kylebeep.legacyconnector.core.numbers.WorldNumbers.Saved(Map.of("ListedMod:listedOre", 900), Map.of()));
            try {
                lane.use(lane.build(saved, false), true);
                assertEquals(900, Block.getIdFromBlock(ore));
                assertEquals(900, Item.getIdFromItem(oreItem), "the item moves with its block");
                assertSame(oreItem, Item.getItemById(900));
                var moves = events.get(0).remappedIds.stream().filter(r -> r.tag.equals("ListedMod:listedOre")).toList();
                assertEquals(2, moves.size(), "one of the block, one of its item");
                for (var move : moves) assertEquals(900, move.newId);
            } finally {
                lane.use(null, false);
            }
        } finally {
            LoadController.mcc$setActive(null);
            ItemDataList1710Test.<List<LegacyModRecord>>field("MODS").remove(mod);
            ItemDataList1710Test.<Map<String, LegacyModRecord>>field("BY_LEGACY_ID").remove("listedmod");
        }
    }

    @Test
    void blocksTheGameGaveNoItemHaveNone() {
        for (Block block : new Block[] {Blocks.bed, Blocks.cake, Blocks.lit_redstone_lamp, Blocks.wall_sign, Blocks.redstone_wire}) {
            org.junit.jupiter.api.Assertions.assertNull(Item.getItemFromBlock(block), block.getUnlocalizedName());
        }
        for (Block block : new Block[] {Blocks.stone, Blocks.redstone_lamp, Blocks.water, Blocks.fire, Blocks.lit_furnace}) {
            org.junit.jupiter.api.Assertions.assertNotNull(Item.getItemFromBlock(block), block.getUnlocalizedName());
        }
        // not as in the original, where this stack had no item: the layer keeps one, since its own recipes and views come through this constructor
        org.junit.jupiter.api.Assertions.assertNotNull(new legacyconnector.v1_7_10.net.minecraft.item.ItemStack(Blocks.bed).getItem());
    }
}
