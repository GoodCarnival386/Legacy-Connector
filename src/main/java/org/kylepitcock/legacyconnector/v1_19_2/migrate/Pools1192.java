package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import com.mojang.datafixers.util.Pair;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Function;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

/**
 * Template pools of 1.18.2 / 1.19.2 jars (forward stage C): a pool carried its own name and its fallback's name, and {@code Pools.register(pool)}
 * registered it under that name. 1.19.3 gave the pool a fallback holder and no name (the registry key is the name). The layer keeps the name of each
 * pool it makes for the register call.
 */
public final class Pools1192 {
    private Pools1192() {}

    private static final Map<StructureTemplatePool, ResourceLocation> NAMES = Collections.synchronizedMap(new WeakHashMap<>());

    private static Holder<StructureTemplatePool> fallback(ResourceLocation id) {
        return BuiltinRegistries1192.reference(ResourceKey.create(Registries.TEMPLATE_POOL, id));
    }

    /** {@code new StructureTemplatePool(name, fallback, elements, projection)}. */
    public static StructureTemplatePool newPool(ResourceLocation name, ResourceLocation fallback,
            List<Pair<Function<StructureTemplatePool.Projection, ? extends StructurePoolElement>, Integer>> elements, StructureTemplatePool.Projection projection) {
        StructureTemplatePool pool = new StructureTemplatePool(fallback(fallback), elements, projection);
        NAMES.put(pool, name);
        return pool;
    }

    /** {@code new StructureTemplatePool(name, fallback, elements)}. */
    public static StructureTemplatePool newPool(ResourceLocation name, ResourceLocation fallback, List<Pair<StructurePoolElement, Integer>> elements) {
        StructureTemplatePool pool = new StructureTemplatePool(fallback(fallback), elements);
        NAMES.put(pool, name);
        return pool;
    }

    /** {@code StructureTemplatePool.getName()}: the name the pool was made with, or null for one the layer did not make. */
    public static ResourceLocation getName(StructureTemplatePool pool) {
        return NAMES.get(pool);
    }

    /** {@code Pools.register(pool)}: registers the pool under its own name. */
    @SuppressWarnings("unchecked")
    public static Holder<StructureTemplatePool> register(StructureTemplatePool pool) {
        ResourceLocation name = NAMES.get(pool);
        if (name == null) throw new IllegalStateException("Legacy Connector: a template pool without a 1.19.2 name cannot be registered by name");
        return BuiltinRegistries1192.register((Registry<StructureTemplatePool>) BuiltinRegistries1192.registry("TEMPLATE_POOL"), name, pool);
    }
}
