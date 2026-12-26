package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import legacyconnector.v1_7_10.net.minecraft.world.gen.layer.GenLayer;
import org.junit.jupiter.api.Test;

/** The biome map keeps what a mod's layer answered, also when the layer writes its next answer into the same array. */
class LegacyBiomeLayersTest {
    @Test
    void aLayerThatReusesItsArrayDoesNotChangeWhatIsKept() {
        class OneArray extends GenLayer {
            private int[] out = new int[0];

            OneArray() {
                super(1);
            }

            @Override
            public int[] getInts(int x, int z, int w, int h) {
                if (out.length < w * h) out = new int[w * h];
                java.util.Arrays.fill(out, x < 0 ? 7 : 3);
                return out;
            }
        }
        var layers = new LegacyBiomeLayers(null, null, 1, Map.of());
        layers.layer = new OneArray();
        assertEquals(3, layers.legacyAt(5, 5));
        assertEquals(7, layers.legacyAt(-5, 5));
        assertEquals(3, layers.legacyAt(5, 5));
        assertEquals(3, layers.legacyAt(6, 9));
    }
}
