package org.kylebeep.legacyconnector.v1_7_10.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.world.gen.structure.MapGenVillage;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A 1.7.10 village too small to be built is still none after loading: every start read back counted as a village. */
class VillageStartSaved1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theFlagIsReadAndWritten() {
        var saved = new NBTTagCompound();
        saved.setBoolean("Valid", false);
        var start = new MapGenVillage.Start();
        assertTrue(start.isSizeableStructure(), "made without a world it stands for a modern village");
        start.func_143017_b(saved);
        assertFalse(start.isSizeableStructure());
        var again = new NBTTagCompound();
        start.func_143022_a(again);
        assertTrue(again.hasKey("Valid"));
        assertEquals(false, again.getBoolean("Valid"));
        saved.setBoolean("Valid", true);
        start.func_143017_b(saved);
        assertTrue(start.isSizeableStructure());
    }
}
