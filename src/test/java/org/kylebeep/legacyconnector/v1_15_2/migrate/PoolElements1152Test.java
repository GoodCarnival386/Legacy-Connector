package org.kylebeep.legacyconnector.v1_15_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.common.collect.ImmutableList;
import com.google.gson.JsonElement;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.pools.ListPoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_19_2.migrate.PoolsOfAWorld;

/**
 * What 1.14 and 1.15 mods do with the game's jigsaw pools: find an element by its text, share its weight with one of their own or leave it out, and
 * write the pool's list back. The pools of a world get the same.
 */
class PoolElements1152Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        if (net.neoforged.fml.loading.LoadingModList.get() == null) {
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        }
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void anElementAnswersTheTextOf1152() {
        var single = Structures1152.single("m:village/totem");
        assertEquals("Single[m:village/totem]", PoolElementNames1152.objectName(single));
        assertEquals("Single[m:village/totem]", PoolElementNames1152.stringOf(single));
        var plain = StructurePoolElement.single("m:a").apply(StructureTemplatePool.Projection.RIGID);
        assertEquals("List[Single[m:a], Single[m:village/totem]]",
                PoolElementNames1152.objectName(new ListPoolElement(List.of(plain, single), StructureTemplatePool.Projection.RIGID)));
        assertEquals("Empty", PoolElementNames1152.objectName(StructurePoolElement.empty().apply(StructureTemplatePool.Projection.RIGID)));
        assertEquals("null", PoolElementNames1152.stringOf(null));
        assertEquals("abc", PoolElementNames1152.objectName("abc"));
        assertEquals("oak_planks", PoolElementNames1152.objectName(net.minecraft.world.item.Items.OAK_PLANKS));
    }

    @Test
    void aFeatureElementNamesItsFeature() {
        StructureTemplatePool trees = pool("village/plains/trees");
        assertEquals("Feature[minecraft:tree]", PoolElementNames1152.objectName(Structures1152.rawTemplates(trees).get(0).getFirst()));
    }

    private static StructureTemplatePool pool(String path) {
        StructureTemplatePool pool = LegacyTemplatePools1152.pools().getPool(ResourceLocation.withDefaultNamespace(path));
        assertNotNull(pool);
        return pool;
    }

    private static Map<String, Integer> weights(StructureTemplatePool pool) {
        Map<String, Integer> out = new TreeMap<>();
        for (var e : Structures1152.rawTemplates(pool)) out.merge(PoolElementNames1152.objectName(e.getFirst()), e.getSecond(), Integer::sum);
        return out;
    }

    private static Map<String, Integer> tried(StructureTemplatePool pool) {
        Map<String, Integer> out = new TreeMap<>();
        for (var e : pool.getShuffledTemplates(net.minecraft.util.RandomSource.create(1))) out.merge(PoolElementNames1152.objectName(e), 1, Integer::sum);
        return out;
    }

    @Test
    void theWorldsPoolGetsTheWeightsAModWroteBack() {
        ResourceKey<StructureTemplatePool> key = ResourceKey.create(Registries.TEMPLATE_POOL, ResourceLocation.withDefaultNamespace("village/plains/houses"));
        var data = VanillaRegistries.createLookup();
        DynamicOps<JsonElement> ops = data.createSerializationContext(JsonOps.INSTANCE);
        StructureTemplatePool read = pool("village/plains/houses");
        StructureTemplatePool world = data.lookupOrThrow(Registries.TEMPLATE_POOL).getOrThrow(key).value();
        assertEquals(weights(world), weights(read), "the pool a mod reads before a world holds the game's houses");
        Map<String, Integer> expected = weights(world);
        String shared = "Single[minecraft:village/plains/houses/plains_temple_3]", dropped = "Single[minecraft:village/plains/houses/plains_temple_4]";
        assertEquals(2, expected.get(shared));
        assertEquals(2, expected.get(dropped));

        List<Pair<StructurePoolElement, Integer>> list = new ArrayList<>(Structures1152.rawTemplates(read));
        Pair<StructurePoolElement, Integer> old = list.stream().filter(e -> PoolElementNames1152.objectName(e.getFirst()).equals(shared)).findFirst().orElseThrow();
        assertTrue(list.removeIf(e -> e == old || PoolElementNames1152.objectName(e.getFirst()).equals(dropped)));
        list.add(Pair.of(old.getFirst(), 1));
        list.add(Pair.of(Structures1152.single("m:village/plains/houses/plains_temple_3"), 1));
        list.add(Pair.of(Structures1152.single("m:village/plains/houses/trainer"), 400));
        Structures1152.setRawTemplates(read, ImmutableList.copyOf(list));

        PoolsOfAWorld.apply(k -> k.equals(key) ? world : null, ops);
        expected.put(shared, 1);
        expected.remove(dropped);
        expected.put("Single[m:village/plains/houses/plains_temple_3]", 1);
        expected.put("Single[m:village/plains/houses/trainer]", 400);
        assertEquals(expected, weights(world));
        assertEquals(expected, tried(world));
    }
}
