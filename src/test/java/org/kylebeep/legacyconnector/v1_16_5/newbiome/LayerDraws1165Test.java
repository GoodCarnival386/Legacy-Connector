package org.kylebeep.legacyconnector.v1_16_5.newbiome;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.layer.RegionHillsLayer;

class LayerDraws1165Test {
    @Test
    void everyAnswerHasItsChance() {
        // one in four, then one of three; without the first draw the pixel stays
        Map<Integer, Double> answers = LayerDraws1165.of(c -> c.nextRandom(4) == 0 ? 10 + c.nextRandom(3) : 1);
        assertEquals(java.util.Set.of(1, 10, 11, 12), answers.keySet());
        assertEquals(0.75, answers.get(1), 1e-9);
        for (int i = 10; i < 13; i++) assertEquals(1 / 12.0, answers.get(i), 1e-9);
    }

    /** A weighted list drawn over the whole range of int, as biome mods pick a hill: 1, 7 and 8 of 16. */
    @Test
    void aWeightedListKeepsItsWeights() {
        Map<Integer, Double> answers = LayerDraws1165.of(c -> {
            double target = (double) c.nextRandom(Integer.MAX_VALUE) * 16 / Integer.MAX_VALUE;
            return target < 1 ? 1 : target < 8 ? 7 : 8;
        });
        assertEquals(1 / 16.0, answers.get(1), 0.01);
        assertEquals(7 / 16.0, answers.get(7), 0.01);
        assertEquals(8 / 16.0, answers.get(8), 0.01);
    }

    @Test
    void theHillsLayersOwnAnswers() {
        // 1.16's desert (2) is desert hills (17) in one of three pixels; river noise 4 takes neither mutation path
        Map<Integer, Double> desert = LayerDraws1165.of(c -> RegionHillsLayer.INSTANCE.applyPixel(c, (x, z) -> 2, (x, z) -> 4, 0, 0));
        assertEquals(java.util.Set.of(2, 17), desert.keySet());
        assertEquals(1 / 3.0, desert.get(17), 1e-9);
        // plains (1): wooded hills (18) in a third of those, else forest (4)
        Map<Integer, Double> plains = LayerDraws1165.of(c -> RegionHillsLayer.INSTANCE.applyPixel(c, (x, z) -> 1, (x, z) -> 4, 0, 0));
        assertEquals(1 / 9.0, plains.get(18), 1e-9);
        assertEquals(2 / 9.0, plains.get(4), 1e-9);
    }

    @Test
    void anEndlessPixelStops() {
        assertEquals(1, LayerDraws1165.of(c -> {
            for (int i = 0; i < 40; i++) c.nextRandom(64);
            return 5;
        }).get(5), 1e-9);
    }
}
