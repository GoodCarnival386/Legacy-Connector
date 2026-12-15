package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

/** Forge 1.19.2's LootTableLoadEvent.getLootTableManager(): without a running server (the first load) an empty manager, never an error. */
class LootTableManager1192Test {
    @org.junit.jupiter.api.BeforeAll
    static void bootstrap() throws Exception {
        Worldgen1192Test.bootstrap();
    }

    @Test
    void withoutAServerTheManagerIsEmpty() {
        var data = Loot1192.lootTableManager(null);
        assertNotNull(data);
        assertSame(net.minecraft.world.level.storage.loot.LootTable.EMPTY,
                data.getLootTable(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("lctest", "none")));
    }
}
