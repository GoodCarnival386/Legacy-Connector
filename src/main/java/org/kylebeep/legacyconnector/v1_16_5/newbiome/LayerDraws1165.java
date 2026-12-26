package org.kylebeep.legacyconnector.v1_16_5.newbiome;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.ToIntFunction;
import net.minecraft.world.level.levelgen.synth.ImprovedNoise;
import org.kylebeep.legacyconnector.v1_16_5.newbiome.context.Context;

/**
 * Every answer a layer's pixel can give and how often it gives it: the pixel is asked once for each way its draws can fall. A draw from many numbers (a
 * weighted list drawn over the whole range of int) is asked at {@link #SAMPLES} evenly spaced ones.
 */
public final class LayerDraws1165 {
    /** Draws from up to this many numbers are tried with each of them. */
    static final int EACH = 64;
    static final int SAMPLES = 120;
    /** Questions for one pixel. What is not asked by then does not count, so the answers found share the whole. */
    static final int MOST = 20_000;

    private LayerDraws1165() {}

    /** One way the draws fall: the choice taken at each, of how many. */
    private static final class Draws implements Context {
        final List<int[]> taken = new ArrayList<>();
        int at;
        double chance;

        @Override
        public int nextRandom(int bound) {
            if (at == taken.size()) taken.add(new int[] {0, Math.max(1, bound <= EACH ? bound : SAMPLES)});
            int[] draw = taken.get(at++);
            chance /= draw[1];
            return bound <= EACH ? draw[0] : (int) ((2L * draw[0] + 1) * bound / (2L * draw[1]));
        }

        @Override
        public ImprovedNoise getBiomeNoise() {
            return null;
        }

        /** Moves on to the next way; false after the last. */
        boolean next() {
            while (taken.size() > at) taken.remove(taken.size() - 1);
            while (!taken.isEmpty()) {
                int[] last = taken.get(taken.size() - 1);
                if (++last[0] < last[1]) return true;
                taken.remove(taken.size() - 1);
            }
            return false;
        }
    }

    public static Map<Integer, Double> of(ToIntFunction<Context> pixel) {
        Map<Integer, Double> answers = new LinkedHashMap<>();
        Draws draws = new Draws();
        double asked = 0;
        int questions = 0;
        do {
            draws.at = 0;
            draws.chance = 1;
            int answer = pixel.applyAsInt(draws);
            answers.merge(answer, draws.chance, Double::sum);
            asked += draws.chance;
        } while (draws.next() && ++questions < MOST);
        double all = asked;
        answers.replaceAll((k, v) -> v / all);
        return answers;
    }
}
