package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.world.food.FoodConstants;
import org.junit.jupiter.api.Test;

/** A food eaten through 1.20.1's {@code eat(food, modifier)} fills as much as its component says. */
class LegacyFoodEat1201Test {
    @Test
    void theModifierGivesTheComponentsSaturationBack() {
        float[][] foods = {{4, 2.4F}, {8, 12.8F}, {1, 0.2F}, {6, 14.4F}, {2, 0}}; // apple, steak, dried kelp's kind, golden carrot, no saturation
        for (float[] f : foods) {
            assertEquals(f[1], FoodConstants.saturationByModifier((int) f[0], LegacyFood1201.modifier((int) f[0], f[1])), 1.0E-5F, f[0] + " " + f[1]);
        }
    }
}
