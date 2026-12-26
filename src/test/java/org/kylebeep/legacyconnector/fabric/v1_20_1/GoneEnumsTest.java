package org.kylebeep.legacyconnector.fabric.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class GoneEnumsTest {
    private static final String CATEGORY = "org/kylebeep/legacyconnector/v1_20_1/migrate/LegacyEnchantmentCategory";

    /** The shape of Fabric-ASM's {@code EnumAdder.EnumAddition}. */
    public static final class Addition {
        public final String name;
        public final String structClass;

        Addition(String name, String structClass) {
            this.name = name;
            this.structClass = structClass;
        }
    }

    public enum Kept {
        A
    }

    @Test
    void constantsOfAGoneEnumAreKeptForItsStandIn() {
        assertTrue(GoneEnums.take(CATEGORY, List.of(new Addition("ANVIL", "my.mod.Anvil"))));
        assertEquals("ANVIL", GoneEnums.drain(CATEGORY).get(0)[0]);
        assertTrue(GoneEnums.drain(CATEGORY).isEmpty());
        assertTrue(GoneEnums.take("net/minecraft/class_9999999", List.of(new Addition("X", null))));
        assertTrue(GoneEnums.take("net/minecraft/class_1886", List.of(new Addition("LATE", null))));
        assertEquals("LATE", GoneEnums.drain(CATEGORY).get(0)[0]);
    }

    @Test
    void anEnumOfTheGameIsFabricAsmsBusiness() {
        assertFalse(GoneEnums.take("net/minecraft/world/entity/Pose", List.of()));
    }

    @Test
    void aMissingConstantIsSaidInWords() {
        assertEquals(Kept.A, GoneEnums.get(Kept.class, "A"));
        assertThrows(IllegalArgumentException.class, () -> GoneEnums.get(Kept.class, "B"));
        assertEquals(Kept.A, GoneEnums.lookup(Kept.class, "A"));
        assertThrows(IllegalArgumentException.class, () -> GoneEnums.lookup(Kept.class, "B"));
    }
}
