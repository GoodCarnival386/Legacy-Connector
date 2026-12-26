package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.function.Function;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;

/**
 * Pool names of the game's tables, as Forge gave them. The tables' own files name no pool: Forge 1.14 to 1.20.1 called the first one "main" and
 * the following ones "pool1", "pool2"; NeoForge 1.21.1 calls the first of several "pool0" (the others as Forge did). A mod that asks a chest
 * table of the game for "main" in {@code LootTableLoadEvent} would get nothing.
 */
public final class LootPools1201 {
    private LootPools1201() {
    }

    public static LootPool getPool(LootTable table, String name) {
        return forge(name, table::getPool);
    }

    public static LootPool removePool(LootTable table, String name) {
        LootPool pool = getPool(table, name);
        return pool == null ? null : table.removePool(pool.getName());
    }

    /** The pool a Forge mod means by {@code name}, asked of the table's own lookup. */
    static <P> P forge(String name, Function<String, P> pools) {
        P pool = pools.apply(name);
        return pool == null && "main".equals(name) ? pools.apply("pool0") : pool;
    }
}
