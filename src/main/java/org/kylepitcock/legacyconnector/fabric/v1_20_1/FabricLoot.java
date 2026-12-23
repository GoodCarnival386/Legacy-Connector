package org.kylepitcock.legacyconnector.fabric.v1_20_1;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.level.storage.loot.LootTable;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyLootData;

/**
 * The parameters Fabric API's loot table events (loot api v2) had up to 1.20.4 and dropped: {@code (ResourceManager, LootDataManager, Identifier, ...)} is
 * {@code (RegistryKey, ...)} since. The events still fire at the same place, while the tables are loaded.
 */
public final class FabricLoot {
    private FabricLoot() {}

    /** The resources the running load reads. */
    public static ResourceManager resources(ResourceKey<LootTable> table) {
        return LegacyLootData.loadingResources();
    }

    /** The manager being filled: in 1.20.1 too it answered nothing of the load that was still going on. */
    public static LegacyLootData lootData(ResourceKey<LootTable> table) {
        return new LegacyLootData();
    }

    /** {@code ALL_LOADED}: the finished tables as the manager that held them. */
    public static LegacyLootData loaded(Registry<LootTable> tables) {
        return LegacyLootData.of(tables);
    }
}
