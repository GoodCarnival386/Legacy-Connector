package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import org.kylepitcock.legacyconnector.core.problems.LegacyProblems;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * A loot table after the loot-load event's handlers: an entry a handler put into a pool that is null (an entry a legacy constructor could not build, an
 * array grown past its filled length) fails 1.21.1's validation of every table, which stops the server's whole data pack load. The null entries are
 * dropped (they could not have dropped anything) and counted as a loss on the table.
 */
public final class LootNullEntries1201 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Loot");

    private LootNullEntries1201() {}

    private static boolean hasNull(List<?> list) {
        for (Object o : list) if (o == null) return true;
        return false;
    }

    public static LootTable dropNullEntries(ResourceLocation id, LootTable table) {
        if (table == null || table.pools == null) return table;
        int dropped = 0;
        for (LootPool pool : table.pools) {
            // not contains(null): the immutable lists 1.21.1's codecs build (List.of) throw on a null argument
            if (pool == null || pool.entries == null || !hasNull(pool.entries)) continue;
            List<LootPoolEntryContainer> kept = new ArrayList<>(pool.entries.size());
            for (LootPoolEntryContainer entry : pool.entries) {
                if (entry != null) kept.add(entry);
                else dropped++;
            }
            pool.entries = kept;
        }
        if (dropped > 0 && id != null) {
            LOG.warn("Loot table {}: {} pool entr{} added in code {} null and {} dropped (1.21.1 would stop the data pack load on it)", id, dropped,
                    dropped == 1 ? "y" : "ies", dropped == 1 ? "was" : "were", dropped == 1 ? "is" : "are");
            LegacyProblems.record(LegacyProblems.Kind.DROPPED_DATA, id.getNamespace(), "loot_table/" + id,
                    dropped + " null pool entr" + (dropped == 1 ? "y" : "ies") + " added by a loot table load handler, dropped");
        }
        return table;
    }
}
