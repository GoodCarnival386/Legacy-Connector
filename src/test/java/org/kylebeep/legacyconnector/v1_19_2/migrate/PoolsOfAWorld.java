package org.kylebeep.legacyconnector.v1_19_2.migrate;

import com.google.gson.JsonElement;
import com.mojang.serialization.DynamicOps;
import java.util.function.Function;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

/** For tests of other packages: what mods did to the game's pools before a world, put into a world's pools as at server start. */
public final class PoolsOfAWorld {
    private PoolsOfAWorld() {}

    public static void apply(Function<ResourceKey<StructureTemplatePool>, StructureTemplatePool> pools, DynamicOps<JsonElement> ops) {
        Pools1192.collectInPlace();
        Pools1192.applyTo(pools, ops);
    }
}
