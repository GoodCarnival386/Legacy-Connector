package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Field;
import java.util.Arrays;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.raid.Raid;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class RaiderTypes1201Test {
    @BeforeAll
    static void game() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void aTypeWithAComputedNameTakesPartInRaids() throws Exception {
        int before = Raid.RaiderType.values().length;
        int[] counts = {0, 0, 1, 0, 0, 1, 0, 2};
        Raid.RaiderType made = RoundCompat.createRaiderType("entity.testmod.brute", EntityType.ILLUSIONER, counts);
        assertNotNull(made);
        assertEquals("entity.testmod.brute", made.name());
        assertEquals(before + 1, Raid.RaiderType.values().length);

        Field walked = Raid.RaiderType.class.getDeclaredField("VALUES");
        walked.setAccessible(true);
        assertSame(made, ((Raid.RaiderType[]) walked.get(null))[before], "the array a raid walks");
        Field entity = Raid.RaiderType.class.getDeclaredField("entityTypeSupplier");
        entity.setAccessible(true);
        assertSame(EntityType.ILLUSIONER, ((java.util.function.Supplier<?>) entity.get(made)).get());
        Field perWave = Raid.RaiderType.class.getDeclaredField("spawnsPerWaveBeforeBonus");
        perWave.setAccessible(true);
        assertEquals(Arrays.toString(counts), Arrays.toString((int[]) perWave.get(made)));

        // the world is opened again: the mod asks again
        assertSame(made, RoundCompat.createRaiderType("entity.testmod.brute", EntityType.ILLUSIONER, counts));
        assertEquals(before + 1, Raid.RaiderType.values().length);
    }
}
