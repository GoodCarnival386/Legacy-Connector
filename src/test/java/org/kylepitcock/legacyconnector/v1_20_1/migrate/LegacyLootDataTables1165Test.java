package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootDataType;
import net.minecraft.world.level.storage.loot.LootTable;
import org.junit.jupiter.api.Test;

/** 1.16's {@code LootTableManager.tables}: a library copies the map, adds its tables and sets it back while the tables load. */
class LegacyLootDataTables1165Test {
    @Test
    void tablesAddedThroughThe116MapAreRegistered() throws Exception {
        LegacyLootData data = new LegacyLootData();
        ResourceLocation existing = ResourceLocation.fromNamespaceAndPath("minecraft", "chests/a");
        LootTable a = LootTable.lootTable().build();
        var apply = LegacyLootData.class.getDeclaredMethod("apply", Map.class);
        apply.setAccessible(true);
        apply.invoke(data, Map.of(LootDataType.TABLE, Map.of(existing, a)));
        assertSame(a, data.tables.get(existing));

        // what the 1.16 library did: copy, add if absent, set back
        Map<ResourceLocation, LootTable> copy = new HashMap<>(data.tables);
        ResourceLocation added = ResourceLocation.fromNamespaceAndPath("lib", "extra");
        LootTable b = LootTable.lootTable().build();
        copy.putIfAbsent(added, b);
        data.tables = copy;

        Map<LegacyLootDataId<?>, ?> elements = data.elements();
        assertEquals(2, elements.size());
        assertSame(b, elements.get(new LegacyLootDataId<>(LootDataType.TABLE, added)));
        assertSame(a, elements.get(new LegacyLootDataId<>(LootDataType.TABLE, existing)));
    }
}
