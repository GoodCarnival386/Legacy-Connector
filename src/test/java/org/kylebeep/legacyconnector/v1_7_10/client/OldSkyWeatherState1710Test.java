package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.function.Consumer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A mod's sky, cloud and weather renderers start in the state the old game called them in. */
class OldSkyWeatherState1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static void called(String what, int kind, double eyeY, boolean skyFog, Consumer<RenderContext.State> check) {
        RenderContext.resetState();
        RenderContext.beginWorld(new PoseStack(), type -> null, 0, 0, kind);
        try {
            LegacyDimensionEffects.enterOldState(what, eyeY, skyFog);
            check.accept(RenderContext.st());
        } finally {
            RenderContext.end();
        }
    }

    @Test
    void rainWritesNoDepthAndIsCulledAndUnlit() {
        called("weather", RenderContext.KIND_WORLD, 70, false, s -> {
            assertFalse(s.depthWrite, "weather depth writes");
            assertFalse(s.lighting, "weather lighting");
            assertFalse(s.lightmap, "weather lightmap");
            assertEquals(0.1F, s.alphaRef, "weather alpha limit");
            assertTrue(s.fog, "weather fog");
            String type = RenderContext.userAttributeType(t -> t).toString();
            assertTrue(type.contains("legacy_depth_515_c15") && type.contains("legacy_cull_1029"), type);
        });
    }

    @Test
    void cloudsKeepTheFramesAlphaLimitOnlyBelowTheCloudPlane() {
        called("clouds", RenderContext.KIND_WORLD, 70, false, s -> {
            assertEquals(0.5F, s.alphaRef, "clouds drawn before the terrain");
            assertTrue(s.depthWrite, "clouds depth writes");
            assertFalse(s.lightmap, "clouds lightmap");
        });
        called("clouds", RenderContext.KIND_WORLD, 200, false, s -> assertEquals(0.1F, s.alphaRef, "clouds drawn after the water"));
    }

    @Test
    void theSkyHasFogOnlyWhereTheOldGameSwitchedItOn() {
        called("sky", RenderContext.KIND_SKY, 200, false, s -> {
            assertFalse(s.fog, "1.7.10 sky fog");
            assertEquals(0.5F, s.alphaRef, "sky alpha limit");
            assertFalse(s.lighting, "sky lighting");
        });
        called("sky", RenderContext.KIND_SKY, 70, true, s -> assertTrue(s.fog, "1.12.2 sky fog"));
    }
}
