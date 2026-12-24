package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.event.FMLModIdMappingEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.numbers.WorldNumbers;

/** 1.12.2 mods save numbers of blocks and items: the game's own are 1.12.2's, all others stay as the world has them. */
class Numbers1122Test {
    private static final ResourceLocation ITEMS = new ResourceLocation("minecraft", "items"), BLOCKS = new ResourceLocation("minecraft", "blocks");
    private final List<FMLModIdMappingEvent> told = new ArrayList<>();
    private final Numbers1122 lane = new Numbers1122(told::add);
    private final List<ResourceLocation> added = new ArrayList<>();

    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @AfterEach
    void start() {
        lane.use(null, false);
        Registries1122.BLOCKS.mcc$forgetEarlier();
        Registries1122.ITEMS.mcc$forgetEarlier();
        for (var name : added) {
            Registries1122.ITEMS.remove(name);
            Registries1122.BLOCKS.remove(name);
        }
    }

    private Item item(String name) {
        Item item = new Item();
        item.setRegistryName("numbers1122", name);
        Registries1122.ITEMS.registerVanilla(item);
        added.add(item.getRegistryName());
        return item;
    }

    private Block block(String name) {
        Block block = new Block(Material.ROCK);
        block.setRegistryName("numbers1122", name);
        Registries1122.BLOCKS.registerVanilla(block);
        added.add(block.getRegistryName());
        return block;
    }

    private static Item modern(net.minecraft.world.item.Item item) {
        return Stacks1122.fromModern(new net.minecraft.world.item.ItemStack(item)).getItem();
    }

    private static WorldNumbers.Saved saved(String name, int number) {
        return new WorldNumbers.Saved(Map.of(name, number), Map.of());
    }

    @Test
    void theGamesOwnHaveTheNumbersOf1122() {
        assertEquals(0, Block.getIdFromBlock(Blocks.AIR));
        assertEquals(1, Block.getIdFromBlock(Blocks.STONE));
        assertSame(Blocks.ANVIL, Block.getBlockById(145));
        assertEquals(264, Item.getIdFromItem(Items.DIAMOND));
        assertSame(Items.DIAMOND, Item.getItemById(264));
        assertEquals(1, Item.getIdFromItem(Item.getItemFromBlock(Blocks.STONE)));
        assertEquals(2256, Item.getIdFromItem(Items.RECORD_13));
        assertEquals(1 + (3 << 12), Block.getStateId(Blocks.STONE.getStateFromMeta(3)));
        assertNull(Item.getItemById(9), "water was no item");
        List<String> wrong = new ArrayList<>();
        VanillaNumbers1122.BLOCKS.forEach((name, n) -> {
            Block b = Block.getBlockById(n);
            if (b == null || Block.getIdFromBlock(b) != n) wrong.add("block " + name + " " + n + " " + b);
        });
        VanillaNumbers1122.ITEMS.forEach((name, n) -> {
            Item i = Item.getItemById(n);
            if (n != 0 && (i == null || Item.getIdFromItem(i) != n)) wrong.add("item " + name + " " + n + " " + i);
        });
        assertEquals(List.of(), wrong);
    }

    @Test
    void everyModernOneComesBackFromItsNumber() {
        List<String> wrong = new ArrayList<>(); // all of them in one run
        for (boolean open : new boolean[] {false, true}) {
            if (open) lane.use(lane.build(Map.of(), false), true);
            for (var m : BuiltInRegistries.ITEM) {
                Item i = modern(m);
                if (i == null || m == net.minecraft.world.item.Items.AIR) continue;
                int n = Item.getIdFromItem(i);
                if (n <= 0 || n >= 32000 || Item.getItemById(n) != i) wrong.add("item " + m + " " + n + " " + open);
            }
            for (var m : BuiltInRegistries.BLOCK) {
                var state = StatesBridge1122.toLegacy(m.defaultBlockState());
                if (state == null || state.getBlock() == Blocks.AIR) continue;
                int n = Block.getIdFromBlock(state.getBlock());
                if (n <= 0 || open && n >= 4096 || Block.getBlockById(n) != state.getBlock()) wrong.add(m + " " + n + " " + open);
            }
        }
        assertEquals(List.of(), wrong);
    }

    @Test
    void modsGetTheNextFreeNumbersInTheirOrder() {
        Item a = item("a"), b = item("b");
        Block c = block("c"), d = block("d");
        int first = Item.getIdFromItem(a);
        assertTrue(first >= 4096);
        assertEquals(first + 1, Item.getIdFromItem(b));
        assertTrue(Block.getIdFromBlock(c) >= 256 && Block.getIdFromBlock(c) < 4096);
        assertEquals(Block.getIdFromBlock(c) + 1, Block.getIdFromBlock(d));
        assertSame(b, Item.getItemById(first + 1));
    }

    @Test
    void anOpenWorldsNumbersCount() {
        Item a = item("e");
        Block c = block("f");
        int startA = Item.getIdFromItem(a), startC = Block.getIdFromBlock(c);
        lane.use(lane.build(Map.of("item", saved("numbers1122:e", 9000), "block", saved("numbers1122:f", 3000)), false), true);
        assertEquals(9000, Item.getIdFromItem(a));
        assertSame(a, Item.getItemById(9000));
        assertNotSame(a, Item.getItemById(startA));
        assertEquals(3000 + (5 << 12), Block.getStateId(c.getDefaultState()) + (5 << 12));
        assertSame(c, Block.getBlockById(3000));
        var event = told.get(0);
        assertFalse(event.isFrozen);
        var remap = event.getRemaps(ITEMS).stream().filter(r -> r.key.equals(a.getRegistryName())).findFirst().orElseThrow();
        assertEquals(startA, remap.oldId);
        assertEquals(9000, remap.newId);
        assertTrue(event.getRemaps(BLOCKS).stream().anyMatch(r -> r.key.equals(c.getRegistryName()) && r.newId == 3000));
        assertEquals(1, event.remappedIds.stream().filter(r -> r.tag.equals("numbers1122:e")).count(), "as 1.8.9 to 1.11.2 mods read it");
        lane.use(null, true);
        assertEquals(startA, Item.getIdFromItem(a));
        assertEquals(startC, Block.getIdFromBlock(c));
        assertTrue(told.get(1).isFrozen);
        assertTrue(told.get(1).getRegistries().isEmpty());
    }

    @Test
    void anotherModBeforeItChangesNothing() {
        item("g");
        var first = lane.build(Map.of(), false);
        Map<String, WorldNumbers.Saved> file = new HashMap<>();
        first.forEach((name, t) -> file.put(name, t.saved()));
        lane.use(first, false);
        int crimson = Item.getIdFromItem(modern(net.minecraft.world.item.Items.CRIMSON_STEM));
        lane.use(null, false);
        item("h");
        lane.use(lane.build(file, false), false);
        assertEquals(crimson, Item.getIdFromItem(modern(net.minecraft.world.item.Items.CRIMSON_STEM)));
        assertNotEquals(crimson, Item.getIdFromItem(Item.REGISTRY.getObject(new ResourceLocation("numbers1122", "h"))));
    }

    @Test
    void aGoneModsNumberIsNobodys() {
        Item a = item("i");
        int start = Item.getIdFromItem(a);
        lane.use(lane.build(Map.of("item", saved("gone:thing", start)), false), false);
        assertNotEquals(start, Item.getIdFromItem(a));
        assertNull(Item.getItemById(start));
    }

    /** Builds from before the tables numbered everything, the game's own too, by its place in the registry. */
    private static Map<String, Integer> places(legacyconnector.v1_12_2.net.minecraft.util.registry.RegistryNamespaced<ResourceLocation, ?> registry) {
        Map<String, Integer> out = new java.util.LinkedHashMap<>();
        for (var name : registry.getKeys()) out.put(name.toString(), out.size());
        return out;
    }

    private void check(Map<String, Integer> blocks, Map<String, Integer> items) {
        List<String> wrong = new ArrayList<>();
        blocks.forEach((name, n) -> {
            Block b = Block.REGISTRY.getObject(new ResourceLocation(name));
            if (Block.getIdFromBlock(b) != n || Block.getBlockById(n) != b) wrong.add("block " + name + " " + n + " " + Block.getIdFromBlock(b));
        });
        items.forEach((name, n) -> {
            Item i = Item.REGISTRY.getObject(new ResourceLocation(name));
            if (Item.getIdFromItem(i) != n || Item.getItemById(n) != i) wrong.add("item " + name + " " + n + " " + Item.getIdFromItem(i));
        });
        assertEquals(List.of(), wrong);
    }

    @Test
    void aWorldOfAnEarlierBuildKeepsTheNumbersItHad() {
        assertNotNull(Blocks.STONE);
        assertNotNull(Items.DIAMOND);
        Block a = block("j");
        Item b = item("k");
        Item.getIdFromItem(modern(net.minecraft.world.item.Items.TRIDENT)); // asked for while mods load: it had joined the registry
        var blocks = places(Block.REGISTRY);
        var items = places(Item.REGISTRY);
        assertTrue(items.containsKey("minecraft:trident"));
        var tables = lane.build(Map.of(), true);
        lane.use(tables, true);
        check(blocks, items);
        assertNotEquals(1, Block.getIdFromBlock(Blocks.STONE), "it never was the original's");
        assertTrue(told.get(0).getRemaps(BLOCKS).stream().anyMatch(r -> r.key.equals(a.getRegistryName()) && r.newId == blocks.get("numbers1122:j")));
        Map<String, WorldNumbers.Saved> file = new HashMap<>();
        tables.forEach((name, t) -> file.put(name, t.saved()));
        lane.use(null, false);
        assertEquals(1, Block.getIdFromBlock(Blocks.STONE));
        // the next start, with one mod more
        Registries1122.BLOCKS.mcc$forgetEarlier();
        Registries1122.ITEMS.mcc$forgetEarlier();
        Block later = block("l");
        Item laterItem = item("m");
        lane.use(lane.build(file, false), false);
        check(blocks, items);
        int n = Block.getIdFromBlock(later), m = Item.getIdFromItem(laterItem);
        assertFalse(blocks.containsValue(n), "a number of its own: " + n);
        assertFalse(items.containsValue(m), "a number of its own: " + m);
        assertSame(later, Block.getBlockById(n));
        assertSame(laterItem, Item.getItemById(m));
        assertSame(b, Item.getItemById(items.get("numbers1122:k")));
    }

    /** Every number leads back to what has it, in such a world too. */
    @Test
    void modernOnesHaveNumbersInAWorldOfAnEarlierBuild() {
        lane.use(lane.build(Map.of(), true), false);
        List<String> wrong = new ArrayList<>();
        for (var m : BuiltInRegistries.BLOCK) {
            var state = StatesBridge1122.toLegacy(m.defaultBlockState());
            if (state == null || state.getBlock() == Blocks.AIR) continue;
            int n = Block.getIdFromBlock(state.getBlock());
            if (n < 0 || Block.getBlockById(n) != state.getBlock()) wrong.add(m + " " + n);
        }
        assertEquals(List.of(), wrong);
    }

    @Test
    void theEventAfterLoadingSaysNothingMoved() {
        lane.loaded();
        assertTrue(told.get(0).isFrozen);
        assertTrue(told.get(0).getRegistries().isEmpty());
    }
}
