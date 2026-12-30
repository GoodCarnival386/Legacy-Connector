package org.kylebeep.legacyconnector.compat.nei;

import com.google.common.collect.MapMaker;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.kylebeep.legacyconnector.client.hud.HudLayout;

/**
 * How far a shown page goes over its frame on each side, in the viewer's pixels. NEI and the old JEI let a recipe draw past its place and past their
 * window. The JEI of today cuts that off, and both viewers would put their item list on it.
 */
public record PageSpill(int left, int top, int right, int bottom) {
    public static final PageSpill NONE = new PageSpill(0, 0, 0, 0);
    private static final int FAR = 100_000;
    /** By the object the viewer has for the recipe (the object itself). */
    private static final Map<Object, PageSpill> SHOWN = new MapMaker().weakKeys().makeMap();

    /** {@code drawn}: bounds {left, top, right, bottom} in the page's own pixels, null for nothing. {@code fit}: how the page is shown. */
    static PageSpill of(int[][] drawn, int width, int height, PageFit fit) {
        int left = 0, top = 0, right = 0, bottom = 0;
        for (int[] b : drawn) {
            // a shade over the whole screen is not the page
            if (b == null || b[2] - b[0] > PageSize.MOST || b[3] - b[1] > PageSize.MOST) continue;
            left = Math.max(left, -b[0]);
            top = Math.max(top, -b[1]);
            right = Math.max(right, b[2] - width);
            bottom = Math.max(bottom, b[3] - height);
        }
        if (left + top + right + bottom == 0) return NONE;
        return new PageSpill(length(left, fit), length(top, fit), length(right, fit), length(bottom, fit));
    }

    private static int length(int page, PageFit fit) {
        return page == 0 ? 0 : fit.size(page);
    }

    /** Runs {@code draw}, which draws a page at the origin, once far below the screen. */
    public static PageSpill measure(int width, int height, PageFit fit, Consumer<GuiGraphics> draw) {
        Minecraft mc = Minecraft.getInstance();
        GuiGraphics graphics = new GuiGraphics(mc, mc.renderBuffers().bufferSource());
        graphics.pose().translate(0.0F, FAR, 0.0F);
        try {
            int[] b = HudLayout.measure(() -> draw.accept(graphics));
            return b == null ? NONE : of(new int[][] {{b[0], b[1] - FAR, b[0] + b[2], b[1] + b[3] - FAR}}, width, height, fit);
        } finally {
            graphics.flush();
        }
    }

    public static void show(Object recipe, PageSpill spill) {
        SHOWN.put(recipe, spill);
    }

    /** The page is laid out anew: it is measured again when it is drawn. */
    public static void forget(Object recipe) {
        SHOWN.remove(recipe);
    }

    /** Null for a recipe whose page was not measured yet. */
    public static PageSpill known(Object recipe) {
        return SHOWN.get(recipe);
    }

    /** The place {x, y, width, height} of a page with what goes over its frame, null when nothing does. */
    public static int[] area(Object recipe, int x, int y, int width, int height) {
        PageSpill s = recipe == null ? null : SHOWN.get(recipe);
        if (s == null || s.equals(NONE)) return null;
        return new int[] {x - s.left, y - s.top, width + s.left + s.right, height + s.top + s.bottom};
    }
}
