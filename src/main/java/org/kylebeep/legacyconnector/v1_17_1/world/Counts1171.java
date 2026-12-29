package org.kylebeep.legacyconnector.v1_17_1.world;

import net.minecraft.util.valueproviders.ClampedInt;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.util.valueproviders.IntProvider;

/**
 * How often a feature is placed. To 1.16 a count could start below zero (1.16's {@code COUNT} read -10 to 256): a mod writes {@code FeatureSpread.of(-1, 4)} for
 * a plant that is often missing, and a count below one placed nothing. 1.21.1's count placements read 0 to 256 only, so such a feature could not be written
 * as data and was lost altogether. Clamped at zero (as the game writes its own such counts since 1.17) every count keeps its chance.
 */
public final class Counts1171 {
    private Counts1171() {
    }

    public static IntProvider of(IntProvider count) {
        return count.getMinValue() >= 0 ? count : count.getMaxValue() <= 0 ? ConstantInt.of(0) : ClampedInt.of(count, 0, count.getMaxValue());
    }

    public static IntProvider of(int count) {
        return ConstantInt.of(Math.max(0, count));
    }
}
