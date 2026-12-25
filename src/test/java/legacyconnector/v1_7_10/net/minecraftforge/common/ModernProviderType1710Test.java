package legacyconnector.v1_7_10.net.minecraftforge.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** A modern dimension no legacy mod registered answers with its own number; a dimension that does not exist does not. */
class ModernProviderType1710Test {
    @Test void aLoadedModernDimensionAnswersAndAMissingOneThrows() {
        assertEquals(4711, DimensionManager.mcc$unregisteredType(true, 4711));
        assertThrows(IllegalArgumentException.class, () -> DimensionManager.mcc$unregisteredType(false, 4711));
    }
}
