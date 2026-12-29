package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.JsonOps;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.world.storage.loot.LootEntry;
import legacyconnector.v1_12_2.net.minecraft.world.storage.loot.LootEntryItem;
import legacyconnector.v1_12_2.net.minecraft.world.storage.loot.LootPool;
import legacyconnector.v1_12_2.net.minecraft.world.storage.loot.RandomValueRange;
import legacyconnector.v1_12_2.net.minecraft.world.storage.loot.conditions.LootCondition;
import legacyconnector.v1_12_2.net.minecraft.world.storage.loot.functions.LootFunction;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/**
 * Loot a 1.12.2 mod made in code runs its own classes and cannot be written to a file. Whoever writes the game's tables out (a data dump, a loot viewer) gets
 * an error to read. The entry said it was the game's item entry and the condition its "all of", and writing them threw a ClassCastException.
 */
class WrittenLoot1122Test {
    private static HolderLookup.Provider registries;

    @BeforeAll
    static void boot() {
        GameForTests.boot();
        registries = VanillaRegistries.createLookup();
    }

    private static void refused(net.minecraft.world.level.storage.loot.LootPool pool) {
        var table = LootTable.lootTable().build();
        table.addPool(pool);
        var written = LootTable.DIRECT_CODEC.encodeStart(registries.createSerializationContext(JsonOps.INSTANCE), table);
        assertTrue(written.isError(), "written: " + written);
    }

    @Test
    void aTableWithAModsEntry() {
        var entry = new LootEntryItem(Items.STICK, 1, 0, new LootFunction[0], new LootCondition[0], "test:stick");
        refused(Loot1122.modernPool(new LootPool(new LootEntry[] {entry}, new LootCondition[0], new RandomValueRange(1), new RandomValueRange(0), "test")));
    }

    @Test
    void aTableOfTheGameWithAModsCondition() {
        Item stick = net.minecraft.world.item.Items.STICK;
        LootCondition mods = (random, context) -> true;
        refused(net.minecraft.world.level.storage.loot.LootPool.lootPool().name("test").add(LootItem.lootTableItem(stick))
                .when(() -> Loot1122.condition(new LootCondition[] {mods})).build());
    }
}
