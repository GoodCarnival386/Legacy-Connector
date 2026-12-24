package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraftforge.common.MinecraftForge;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.OwnVillages1710;

/** Forge asked for each structure generator of the overworld ({@code InitMapGenEvent}); what a mod gives is hosted, a broken handler costs only its own. */
class OwnVillages1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aModsVillagesAreFound() {
        assertTrue(MapGenStructures1710.replacements().isEmpty(), "the game's own are none");
        var handler = new OwnVillages1710.Handler();
        MinecraftForge.TERRAIN_GEN_BUS.register(handler);
        try {
            var found = MapGenStructures1710.replacements();
            assertEquals(1, found.size());
            assertEquals(OwnVillages1710.class, found.get(0).getClass());
        } finally {
            MinecraftForge.TERRAIN_GEN_BUS.unregister(handler);
        }
    }
}
