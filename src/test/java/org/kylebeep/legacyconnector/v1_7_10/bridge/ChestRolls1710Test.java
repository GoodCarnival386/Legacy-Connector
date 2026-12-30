package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.BiFunction;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.util.WeightedRandomChestContent;
import legacyconnector.v1_7_10.net.minecraftforge.common.ChestGenHooks;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.ChestRoller1710;

/**
 * An item that rolls its chest entry itself ({@code Item.getChestGenBase}) was asked for each chest: {@code ChestGenHooks.getItems} asked every entry's item once and
 * the chest's draws were from that list. It was asked 16 times while the table loaded, and no chest of the world ever held anything else.
 */
class ChestRolls1710Test {
    private static HolderLookup.Provider registries;

    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
        registries = VanillaRegistries.createLookup();
    }

    private static WeightedRandomChestContent star(int n, int weight) {
        var stack = new ItemStack(Items.nether_star);
        var tag = new NBTTagCompound();
        tag.setInteger("n", n);
        stack.setTagCompound(tag);
        return new WeightedRandomChestContent(stack, 1, 1, weight);
    }

    /** What lies in each of {@code chests} dungeon chests, the item's data as text, with one entry of {@code weight} whose item rolls. */
    private static List<List<String>> chests(int chests, int weight, BiFunction<Random, WeightedRandomChestContent, WeightedRandomChestContent> roll) {
        var item = new ChestRoller1710(roll);
        var info = ChestGenHooks.getInfo(ChestGenHooks.DUNGEON_CHEST);
        var stack = new ItemStack(item);
        info.addItem(new WeightedRandomChestContent(stack, 1, 1, weight));
        List<List<String>> out = new ArrayList<>();
        try {
            LootPool pool = ChestLootBridge1710.pool(ChestGenHooks.DUNGEON_CHEST, registries);
            RandomSource random = RandomSource.create(5);
            for (int i = 0; i < chests; i++) {
                List<String> chest = new ArrayList<>();
                if (pool != null) {
                    var context = new LootContext(new LootParams(null, Map.of(), Map.of(), 0.0F), random, registries.asGetterLookup());
                    pool.addRandomItems(s -> chest.add(s.getItem() + " " + s.getComponentsPatch()), context);
                }
                out.add(chest);
            }
        } finally {
            info.removeItem(stack);
        }
        return out;
    }

    @Test
    void eachChestHasARollOfItsOwn() {
        var chests = chests(300, 1_000_000, (random, original) -> star(random.nextInt(1_000_000), original.itemWeight));
        Set<String> all = new HashSet<>();
        for (var chest : chests) {
            assertEquals(1, new HashSet<>(chest).size(), "the draws of one chest are from one list");
            all.addAll(chest);
        }
        // eight draws, less the stacks a later one replaced
        assertEquals(7.03, chests.stream().mapToInt(List::size).average().orElse(0), 0.3, "stacks a chest");
        assertTrue(all.size() > 290, "300 chests hold " + all.size() + " kinds");
    }

    /** Null leaves the entry out of that chest's list, and the weight that counts is the rolled one's. */
    @Test
    void theRollDecidesWhetherAndHowOftenItComes() {
        var half = chests(2000, 1_000_000, (random, original) -> random.nextBoolean() ? null : star(1, original.itemWeight));
        long without = half.stream().filter(List::isEmpty).count();
        assertEquals(1000, without, 120, "chests without it");
        assertEquals(0, chests(200, 1_000_000, (random, original) -> star(1, 0)).stream().mapToInt(List::size).sum(), "rolled weight 0");
    }

    @Test
    void aHookCanGiveAnEntryWithNoWeightAChance() {
        int[] asked = {0};
        var chests = chests(100, 0, (random, original) -> {
            asked[0]++;
            return star(1, 20);
        });
        assertEquals(100, asked[0], "the entry has no weight until the item rolls it");
        assertTrue(chests.stream().flatMap(List::stream).anyMatch(s -> s.contains("nether_star")));
    }

    /** An item that gives its entry back unchanged at first is still asked in each chest. */
    @Test
    void anItemThatGaveTheEntryBackIsAskedAgain() {
        int[] asked = {0};
        var chests = chests(100, 1_000_000, (random, original) -> asked[0]++ < 20 ? original : star(1, original.itemWeight));
        assertTrue(chests.stream().filter(c -> c.stream().anyMatch(s -> s.contains("nether_star"))).count() >= 79, "chests with what it rolled later");
        assertEquals(100, asked[0], 1, "once a chest");
    }

    /** Whoever writes the game's tables out (a data dump, a loot viewer) reads that this one cannot be written. */
    @Test
    void aTableWithSuchAnEntryIsNotWrittenAndThrowsNothing() {
        var info = ChestGenHooks.getInfo(ChestGenHooks.DUNGEON_CHEST);
        var stack = new ItemStack(new ChestRoller1710((random, original) -> original));
        info.addItem(new WeightedRandomChestContent(stack, 1, 1, 1));
        try {
            var table = LootTable.lootTable().build();
            table.addPool(ChestLootBridge1710.pool(ChestGenHooks.DUNGEON_CHEST, registries));
            var written = LootTable.DIRECT_CODEC.encodeStart(registries.createSerializationContext(JsonOps.INSTANCE), table);
            assertTrue(written.isError(), "written: " + written);
        } finally {
            info.removeItem(stack);
        }
    }
}
