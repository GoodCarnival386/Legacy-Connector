package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.Random;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.worldgen.LegacyStructureClasses.Kind;

/** Which classes of 1.12.2 mods are structures of their own. */
class StructureClasses1122Test {
    private static final String GEN = "legacyconnector/v1_12_2/net/minecraft/world/gen/";

    @BeforeAll
    static void boot() throws Exception {
        GameForTests.boot();
    }

    @Test
    void generatorsAndPiecesAreAndTreesAndVillageHousesAreNot() {
        var family = StructureClasses1122.INSTANCE;
        assertEquals(Kind.GENERATOR, family.kind(GEN + "feature/WorldGenerator"));
        assertEquals(Kind.COMPONENT, family.kind(GEN + "structure/StructureComponent"));
        assertNull(family.kind(GEN + "feature/WorldGenAbstractTree"));
        assertNull(family.kind(GEN + "feature/WorldGenMinable"));
        assertNull(family.kind(GEN + "structure/StructureVillagePieces$Village"));
        assertNull(family.kind("legacyconnector/v1_12_2/no/such/Thing"));
    }

    @Test
    void aPieceIsLaidOutByTheConstructorsItsOwnGeneratorCalls() {
        var rand = new Random(1);
        Class<?> i = int.class;
        assertEquals(3, StructureClasses1122.arguments(new Class<?>[] {Random.class, i, i}, rand, 8, 64, 9, false).length);
        Object[] typed = StructureClasses1122.arguments(new Class<?>[] {i, Random.class, i, i}, rand, 8, 64, 9, false);
        assertEquals(0, typed[0]);
        assertEquals(9, typed[3]);
        assertNull(StructureClasses1122.arguments(new Class<?>[] {String.class}, rand, 8, 64, 9, false));
        assertEquals(0, StructureClasses1122.arguments(new Class<?>[0], rand, 8, 64, 9, true).length);
    }
}
