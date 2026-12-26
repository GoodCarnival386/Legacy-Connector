package legacyconnector.v1_7_10.net.minecraft.entity.monster;

import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.Allocated;

/** What a mod's mob inherits from 1.7.10's ambient creatures. */
class SmallMobRules1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void anAmbientCreatureTakesNoLead() throws ReflectiveOperationException {
        assertFalse(Allocated.of(testmod1710.Flutter1710.class).allowLeashing());
    }
}
