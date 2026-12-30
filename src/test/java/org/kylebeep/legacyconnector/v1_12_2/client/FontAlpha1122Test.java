package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.client.renderoracle.RenderTrace;
import org.kylebeep.legacyconnector.v1_7_10.client.RenderContext;

/** 1.12.2's drawString switched the alpha test on first: a DrawBlockHighlightEvent handler, which starts with it off, got readable text. */
class FontAlpha1122Test {
    /** The calls as they are made: GL itself runs on the render thread only, which no test has. */
    private static Object trace(String method) throws Exception {
        var m = RenderTrace.class.getDeclaredMethod(method);
        m.setAccessible(true);
        return m.invoke(null);
    }

    private static List<String> stop() throws Exception {
        List<String> calls = new ArrayList<>();
        for (Object op : (List<?>) trace("stop")) calls.add(((RenderTrace.Op) op).name() + Arrays.toString(((RenderTrace.Op) op).args()));
        return calls;
    }

    @BeforeAll
    static void game(@org.junit.jupiter.api.io.TempDir java.nio.file.Path gameDir) {
        GameForTests.boot();
        if (net.neoforged.fml.loading.FMLPaths.GAMEDIR.get() == null) net.neoforged.fml.loading.FMLPaths.loadAbsolutePaths(gameDir);
    }

    @Test
    void textDrawnCharacterByCharacterHasTheAlphaTestOn() throws Exception {
        List<String> calls;
        FontRenderer font = new FontRenderer() {
            @Override
            public int renderString(String text, float x, float y, int color, boolean dropShadow) {
                RenderTrace.event("the text");
                return 0;
            }
        };
        RenderContext.beginWorld(new PoseStack(), type -> {
            throw new AssertionError("nothing is drawn");
        }, 0, OverlayTexture.NO_OVERLAY);
        try {
            trace("start");
            font.drawString("a", 0, 0, -1);
        } finally {
            calls = stop();
            RenderContext.end();
        }
        assertEquals(List.of("GSM.enableAlpha[]", "the text[]"), calls);
    }
}
