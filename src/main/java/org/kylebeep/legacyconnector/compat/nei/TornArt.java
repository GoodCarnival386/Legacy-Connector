package org.kylebeep.legacyconnector.compat.nei;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.resources.ResourceLocation;

/**
 * Whether a page's background is meant to go over the edge of NEI's window. A panel wider than the window (ChromatiCraft's casting table) ends in a
 * straight edge of its own. Avaritia's table ends in splinters: it is drawn to look as if it breaks out of the window, whose edge has to stay where
 * NEI had it.
 */
final class TornArt {
    /** NEI's window around the place of a recipe. */
    static final int LEFT = -5, RIGHT = 171;
    /** Fewer rows say nothing about an edge. */
    private static final int ROWS = 8;

    private TornArt() {}

    /** A drawn part of a texture: its place in the handler's coordinates and in the texture (0 to 1). */
    record Quad(ResourceLocation texture, double x0, double y0, double x1, double y1, double u0, double v0, double u1, double v1) {}

    interface Art {
        int width();

        int height();

        boolean solid(int x, int y);
    }

    static boolean torn(List<Quad> background, Function<ResourceLocation, Art> arts) {
        for (Quad q : background) {
            double width = q.x1 - q.x0;
            // an arrow or a flame beside the window is no background
            if (q.texture == null || width < PageSize.WIDTH / 2.0 || width > PageSize.MOST || q.u1 <= q.u0 || q.v1 <= q.v0) continue;
            if (q.x1 <= RIGHT && q.x0 >= LEFT) continue;
            Art art = arts.apply(q.texture);
            if (art == null) continue;
            if (q.x1 > RIGHT && uneven(q, art, true) || q.x0 < LEFT && uneven(q, art, false)) return true;
        }
        return false;
    }

    /** Rows that end past the window do so at so many different places that no place has half of them. */
    private static boolean uneven(Quad q, Art art, boolean right) {
        int u0 = (int) Math.round(q.u0 * art.width()), u1 = Math.min(art.width(), (int) Math.round(q.u1 * art.width()));
        int v0 = (int) Math.round(q.v0 * art.height()), v1 = Math.min(art.height(), (int) Math.round(q.v1 * art.height()));
        double step = (q.x1 - q.x0) / Math.max(1, u1 - u0);
        Map<Integer, Integer> ends = new HashMap<>();
        int rows = 0, most = 0;
        for (int y = Math.max(0, v0); y < v1; y++) {
            int at = -1;
            if (right) for (int x = u1 - 1; x >= Math.max(0, u0) && at < 0; x--) at = art.solid(x, y) ? x : -1;
            else for (int x = Math.max(0, u0); x < u1 && at < 0; x++) at = art.solid(x, y) ? x : -1;
            if (at < 0) continue;
            double end = q.x0 + (at - u0 + (right ? 1 : 0)) * step;
            if (right ? end <= RIGHT : end >= LEFT) continue;
            rows++;
            most = Math.max(most, ends.merge(at, 1, Integer::sum));
        }
        return rows >= ROWS && most * 2 < rows;
    }
}
