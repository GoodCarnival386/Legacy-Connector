package org.kylebeep.legacyconnector.v1_19_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * A mod's pool subclass called {@code super(name, fallback, elements)}; 1.21.1's pool has no name, so the constructor's post hook keeps it, and
 * {@code getName()} answers it (never null: a pool the layer knows no name for answers the empty pool's).
 */
class PoolSubclassName1192Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void aSubclassKeepsTheNameItGaveItsSuperCall() {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath("examplemod", "village/houses");
        StructureTemplatePool pool = new StructureTemplatePool(Pools1192.fallbackHolder(ResourceLocation.withDefaultNamespace("empty")), List.of());
        Pools1192.named(pool, id);
        assertEquals(id, Pools1192.getName(pool));
    }

    /**
     * A mod extends one of the game's pools the 1.19.2 way (ATM8 whole-pack run: a village house added to minecraft:village/plains/houses): it reads the
     * pool from the built-in registry before a world exists, counts its elements into a copy, adds its own and overrides. The read answers the game's
     * pool with its houses, and the world's pool gets the mod's house once, with the game's own as they were.
     */
    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void aCopyOfAPoolOfTheGameAddsOnlyTheModsOwnElement() {
        ResourceLocation id = ResourceLocation.withDefaultNamespace("village/desert/houses");
        var registry = (net.minecraft.core.Registry<StructureTemplatePool>) BuiltinRegistries1192.registry("TEMPLATE_POOL");
        StructureTemplatePool old = registry.get(id);
        assertNotNull(old, "the game's pool is answered");
        assertEquals(id, Pools1192.getName(old));
        assertSame(old, registry.get(id), "one per id");
        assertNull(registry.get(ResourceLocation.fromNamespaceAndPath("examplemod", "nothing")), "only the game's pools");
        var shuffled = old.getShuffledTemplates(net.minecraft.util.RandomSource.create(0));
        assertFalse(shuffled.isEmpty(), "with its houses");

        Map<StructurePoolElement, Integer> counted = new LinkedHashMap<>();
        for (StructurePoolElement e : shuffled) counted.merge(e, 1, Integer::sum);
        List<Pair<StructurePoolElement, Integer>> elements = new ArrayList<>();
        counted.forEach((e, weight) -> elements.add(Pair.of(e, weight)));
        elements.add(Pair.of(StructurePoolElement.legacy("examplemod:village/house").apply(StructureTemplatePool.Projection.RIGID), 3));
        StructureTemplatePool copy = Pools1192.newPool(id, Pools1192.getName(old), elements);
        var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.TEMPLATE_POOL, id);
        var holder = Pools1192.registerOrOverride((net.minecraft.core.WritableRegistry) registry, java.util.OptionalInt.empty(), key, copy,
                com.mojang.serialization.Lifecycle.stable());
        assertSame(copy, holder.value(), "queued for the world's pool, not registered over the game's");
        assertFalse(BuiltinRegistries1192.registeredIds(net.minecraft.core.registries.Registries.TEMPLATE_POOL).contains(id));

        var data = net.minecraft.data.registries.VanillaRegistries.createLookup();
        StructureTemplatePool world = data.lookupOrThrow(net.minecraft.core.registries.Registries.TEMPLATE_POOL).getOrThrow(key).value();
        List<Pair<StructurePoolElement, Integer>> before = List.copyOf(Pools1192.rawTemplates(world));
        Pools1192.applyTo(k -> k.equals(key) ? world : null, data.createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE));
        List<Pair<StructurePoolElement, Integer>> after = Pools1192.rawTemplates(world);
        assertEquals(before, after.subList(0, before.size()), "the game's houses as they were");
        assertEquals(1, after.size() - before.size(), "the mod's house, once");
        assertEquals(3, after.get(before.size()).getSecond());
        assertTrue(after.get(before.size()).getFirst().toString().contains("examplemod:village/house"));
    }

    @Test
    void aPoolWithoutAKnownNameIsNeverNull() {
        StructureTemplatePool pool = new StructureTemplatePool(Pools1192.fallbackHolder(ResourceLocation.withDefaultNamespace("empty")), List.of());
        assertEquals(net.minecraft.data.worldgen.Pools.EMPTY.location(), Pools1192.getName(pool));
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void removingABuildingRemovesEveryMatchingRowFromTheWorldPool() {
        // Pool edits are process-wide; use a different key from the legacy write-back tests.
        var id = ResourceLocation.withDefaultNamespace("village/savanna/houses");
        var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.TEMPLATE_POOL, id);
        var registry = (net.minecraft.core.WritableRegistry) BuiltinRegistries1192.registry("TEMPLATE_POOL");
        var original = (StructureTemplatePool) registry.get(id);
        var elements = new ArrayList<>(Pools1192.rawTemplates(original));
        elements.removeFirst();
        Pools1192.registerOrOverride(registry, java.util.OptionalInt.empty(), key,
                Pools1192.newPool(id, Pools1192.getName(original), elements), com.mojang.serialization.Lifecycle.stable());

        var data = net.minecraft.data.registries.VanillaRegistries.createLookup();
        var vanilla = data.lookupOrThrow(net.minecraft.core.registries.Registries.TEMPLATE_POOL).getOrThrow(key).value();
        var rows = new ArrayList<>(Pools1192.rawTemplates(vanilla));
        var removed = rows.getFirst();
        rows.add(Pair.of(removed.getFirst(), 2));
        var world = new StructureTemplatePool(vanilla.getFallback(), rows);
        Pools1192.applyTo(k -> k.equals(key) ? world : null, data.createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE));

        assertEquals(rows.subList(1, rows.size() - 1), Pools1192.rawTemplates(world));
        assertFalse(world.getShuffledTemplates(net.minecraft.util.RandomSource.create(0)).contains(removed.getFirst()));
    }

    /** The game chooses from the flat list alone: what another mod put into it, or took out, without the weighted list is not the change's to undo. */
    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void whatAnotherModDidToTheListTheGameChoosesFromStays() {
        // Pool edits are process-wide: a key of its own
        var id = ResourceLocation.withDefaultNamespace("village/savanna/streets");
        var key = net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.TEMPLATE_POOL, id);
        var registry = (net.minecraft.core.WritableRegistry) BuiltinRegistries1192.registry("TEMPLATE_POOL");
        var original = (StructureTemplatePool) registry.get(id);
        var elements = new ArrayList<>(Pools1192.rawTemplates(original));
        elements.removeFirst();
        Pools1192.registerOrOverride(registry, java.util.OptionalInt.empty(), key,
                Pools1192.newPool(id, Pools1192.getName(original), elements), com.mojang.serialization.Lifecycle.stable());

        var data = net.minecraft.data.registries.VanillaRegistries.createLookup();
        var vanilla = data.lookupOrThrow(net.minecraft.core.registries.Registries.TEMPLATE_POOL).getOrThrow(key).value();
        var rows = new ArrayList<>(Pools1192.rawTemplates(vanilla));
        var world = new StructureTemplatePool(vanilla.getFallback(), rows);
        var chosenFrom = org.kylebeep.legacyconnector.v1_18_2.migrate.Misc1182.poolTemplates(world);
        var foreign = net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement.empty()
                .apply(StructureTemplatePool.Projection.RIGID);
        chosenFrom.add(foreign);
        var takenOut = rows.getLast().getFirst();
        chosenFrom.removeIf(e -> e == takenOut);
        Pools1192.applyTo(k -> k.equals(key) ? world : null, data.createSerializationContext(com.mojang.serialization.JsonOps.INSTANCE));

        var now = org.kylebeep.legacyconnector.v1_18_2.migrate.Misc1182.poolTemplates(world);
        assertFalse(now.contains(rows.getFirst().getFirst()), "the one the mod left out is gone");
        assertTrue(now.contains(foreign), "another mod's piece stays");
        assertFalse(now.contains(takenOut), "what another mod took out does not come back");
    }
}
