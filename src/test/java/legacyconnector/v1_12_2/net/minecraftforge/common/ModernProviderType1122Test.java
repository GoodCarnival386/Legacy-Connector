package legacyconnector.v1_12_2.net.minecraftforge.common;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import legacyconnector.v1_12_2.net.minecraft.world.DimensionType;
import org.junit.jupiter.api.Test;

/** A modern dimension no legacy mod registered still has a provider type; a dimension that does not exist does not. */
class ModernProviderType1122Test {
    @Test void aLoadedModernDimensionAnswersAndAMissingOneThrows() {
        assertSame(DimensionType.OVERWORLD, DimensionManager.mcc$providerType(null, true, 4711));
        assertSame(DimensionType.NETHER, DimensionManager.mcc$providerType(DimensionType.NETHER, false, -1));
        assertThrows(IllegalArgumentException.class, () -> DimensionManager.mcc$providerType(null, false, 4711));
    }
}
