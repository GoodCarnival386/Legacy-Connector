package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.world.gen.structure.MapGenStructure;
import legacyconnector.v1_12_2.net.minecraftforge.common.MinecraftForge;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.OwnVillages1122;

/** Forge asked for each structure generator of the overworld ({@code InitMapGenEvent}); what a mod gives is hosted, a broken handler costs only its own. */
@org.junit.jupiter.api.extension.ExtendWith(org.kylebeep.legacyconnector.NumberTablesReset.class)
class OwnVillages1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aModsVillagesAreFound() {
        assertTrue(MapGenStructures1122.replacements().isEmpty(), "the game's own are none");
        var handler = new OwnVillages1122.Handler();
        MinecraftForge.TERRAIN_GEN_BUS.register(handler);
        try {
            var found = MapGenStructures1122.replacements();
            assertEquals(1, found.size());
            assertEquals(OwnVillages1122.class, found.get(0).getClass());
        } finally {
            MinecraftForge.TERRAIN_GEN_BUS.unregister(handler);
        }
    }

    /** Two generators of one class and name; the second is made after the first has its place in the game (the key and the id are written into data). */
    @Test
    void aGeneratorFoundLaterTakesNoOthersKey() {
        MapGenStructure first = new OwnVillages1122(), second = new OwnVillages1122();
        int before = MapGenStructures1122.sources().size(); // other tests' generators
        try {
            MapGenStructures1122.trackForTest(first);
            var one = List.copyOf(MapGenStructures1122.sources()).get(before);
            MapGenStructures1122.trackForTest(second);
            var both = List.copyOf(MapGenStructures1122.sources());
            assertEquals(before + 2, both.size());
            assertSame(one, both.get(before));
            assertNotEquals(one.key(), both.get(before + 1).key());
            assertNotEquals(one.id(), both.get(before + 1).id());
        } finally {
            MapGenStructures1122.forgetForTest(first);
            MapGenStructures1122.forgetForTest(second);
        }
    }

    @Test
    void stoppingTheServerReleasesTheWorldButKeepsTheRegisteredGenerator() throws Exception {
        MapGenStructure generator = new OwnVillages1122();
        var world = new legacyconnector.v1_12_2.net.minecraft.world.World((net.minecraft.world.level.LevelAccessor) null) {
            @Override public long getSeed() { return 123L; }
        };
        var worldField = legacyconnector.v1_12_2.net.minecraft.world.gen.MapGenBase.class.getDeclaredField("world");
        var dataField = MapGenStructure.class.getDeclaredField("structureData");
        var startsField = MapGenStructure.class.getDeclaredField("structureMap");
        worldField.setAccessible(true);
        dataField.setAccessible(true);
        startsField.setAccessible(true);
        int before = MapGenStructures1122.sources().size();
        try {
            MapGenStructures1122.trackForTest(generator);
            var source = List.copyOf(MapGenStructures1122.sources()).get(before);
            generator.mcc$startAt(world, 0, 0);
            assertSame(world, worldField.get(generator));
            dataField.set(generator, new legacyconnector.v1_12_2.net.minecraft.world.gen.structure.MapGenStructureData("test"));
            @SuppressWarnings("unchecked")
            var starts = (it.unimi.dsi.fastutil.longs.Long2ObjectMap<legacyconnector.v1_12_2.net.minecraft.world.gen.structure.StructureStart>) startsField.get(generator);
            starts.put(0L, new legacyconnector.v1_12_2.net.minecraft.world.gen.structure.StructureStart());
            org.kylebeep.legacyconnector.core.WorldStateReset.serverStopped();
            assertNull(worldField.get(generator));
            assertNull(dataField.get(generator));
            assertTrue(starts.isEmpty());
            assertSame(source, List.copyOf(MapGenStructures1122.sources()).get(before));
        } finally {
            MapGenStructures1122.forgetForTest(generator);
        }
    }

    /** The distances a mod writes into the game's own generator, read by the modern village set. */
    @Test
    void theDistancesAModSetsAreKept() throws Exception {
        var grid = MapGenStructures1122.class.getDeclaredField("villages");
        grid.setAccessible(true);
        for (Object handler : new Object[] {new OwnVillages1122.Closer(), new OwnVillages1122.Subclass()}) {
            MinecraftForge.TERRAIN_GEN_BUS.register(handler);
            try {
                assertTrue(MapGenStructures1122.replacements().isEmpty(), "still the game's rule: nothing to host");
                assertEquals(handler instanceof OwnVillages1122.Closer ? new org.kylebeep.legacyconnector.core.worldgen.LegacyVillageGrid(18, 6) : null, grid.get(null));
            } finally {
                MinecraftForge.TERRAIN_GEN_BUS.unregister(handler);
                grid.set(null, null);
            }
        }
    }
}
