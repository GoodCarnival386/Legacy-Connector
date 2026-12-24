package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.RenderGlobal;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.compat.jdk.ReflectionCompat;

/** The sky's display lists a mod's sky renderer takes from RenderGlobal by reflection and calls (Starminer's space sky). */
class SkyLists1710Test {
    @Test
    void modFindsThreeCompiledListsInARow() throws ReflectiveOperationException {
        RenderGlobal global = Allocated.of(RenderGlobal.class);
        int stars = ReflectionCompat.getInt(RenderGlobal.class.getDeclaredField("starGLCallList"), global);
        assertEquals(stars + 1, ReflectionCompat.getInt(RenderGlobal.class.getDeclaredField("glSkyList"), global));
        assertEquals(stars + 2, ReflectionCompat.getInt(RenderGlobal.class.getDeclaredField("glSkyList2"), global));
        for (int i = 0; i < 3; i++) assertTrue(DisplayLists.exists(stars + i), "list " + i);
        assertEquals(stars, SkyLists.first(), "made once");
    }

    @Test
    void listBeingCompiledGoesOnAfterwards() {
        int outer = DisplayLists.generate(2);
        int[] ran = new int[2];
        DisplayLists.begin(outer, DisplayLists.GL_COMPILE);
        DisplayLists.record(() -> ran[0]++);
        DisplayLists.compile(outer + 1, () -> DisplayLists.record(() -> ran[1]++));
        assertTrue(DisplayLists.recording());
        DisplayLists.record(() -> ran[0]++);
        DisplayLists.end();
        assertFalse(DisplayLists.recording());
        DisplayLists.setBake(false); // baking needs a graphics context
        DisplayLists.call(outer);
        assertArrayEquals(new int[] {2, 0}, ran);
        DisplayLists.call(outer + 1);
        assertArrayEquals(new int[] {2, 1}, ran);
        DisplayLists.setBake(true);
    }

    /** The numbers are what 1.7.10's own RenderGlobal.renderStars gave. */
    @Test
    void starsStandWhereTheyStood() {
        double[] seen = new double[7];
        int[] n = new int[1];
        SkyLists.stars(new Random(10842L), (x, y, z) -> {
            if (n[0] < 2) System.arraycopy(new double[] {x, y, z}, 0, seen, n[0] * 3, 3);
            n[0]++;
            seen[6] += x + 2 * y + 3 * z;
        });
        assertEquals(3120, n[0]);
        assertArrayEquals(new double[] {-53.42527643392977, 69.84777225290135, 47.61379694886983, -53.2247156935331, 70.05602554601528, 47.53238932203829, -2155.102076520859}, seen, 1e-6);
    }
}
