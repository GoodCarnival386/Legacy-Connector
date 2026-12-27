package org.kylebeep.legacyconnector.v1_15_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import net.minecraft.world.entity.npc.CatSpawner;
import net.minecraft.world.level.CustomSpawner;
import net.minecraft.world.level.levelgen.PhantomSpawner;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

class Spawners1152Test {
    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    @Test
    void aModsSpawnerTakesThePlaceOfItsKind() {
        CustomSpawner phantoms = new PhantomSpawner(), cats = new CatSpawner(), own = new PhantomSpawner() {};
        assertEquals(List.of(own, cats), Spawners1152.replaced(List.of(phantoms, cats), own, PhantomSpawner.class));
        assertEquals(List.of(cats, own), Spawners1152.replaced(List.of(cats), own, PhantomSpawner.class));
        assertEquals(List.of(cats), Spawners1152.replaced(List.of(phantoms, cats), null, PhantomSpawner.class));
    }
}
