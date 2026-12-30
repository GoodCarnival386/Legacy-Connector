package org.kylebeep.legacyconnector.compat.jei;

import java.util.ArrayList;
import java.util.List;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import net.minecraft.client.renderer.Rect2i;
import org.kylebeep.legacyconnector.compat.nei.NeiBridge;
import org.kylebeep.legacyconnector.compat.nei.PageFit;
import org.kylebeep.legacyconnector.compat.nei.PageSize;
import org.kylebeep.legacyconnector.compat.nei.PageSpill;

/** {@link PageSpill} in JEI's recipe window: what it cuts off, where it takes the mouse, and what its item list keeps clear of. */
public final class JeiSpill {
    /** The pages that go over their frame, {x, y, width, height}, and the y of the frame, as JEI drew them last. */
    private static List<int[]> areas = List.of();

    private JeiSpill() {}

    /** A recipe of JEI's window with the buttons beside it. */
    public interface Placed {
        IRecipeLayoutDrawable<?> legacyconnector$layout();

        /** Of the corner of its border. */
        void legacyconnector$place(int x, int y);
    }

    /** The recipes themselves (JEI 19.70 has no list of them). */
    public static List<IRecipeLayoutDrawable<?>> layouts(List<?> recipes) {
        List<IRecipeLayoutDrawable<?>> out = new ArrayList<>(recipes.size());
        for (Object o : recipes) if (o instanceof Placed p) out.add(p.legacyconnector$layout());
        return out;
    }

    /** JEI is about to draw these: a page drawn to break out of NEI's window stands at the side of JEI's, which is wider. */
    public static void place(List<?> recipes) {
        int edge = 0;
        for (Object o : recipes) {
            if (!(o instanceof Placed p) || !(p.legacyconnector$layout().getRecipe() instanceof NeiBridge.Recipe recipe) || !PageSize.torn(recipe)) continue;
            if (edge == 0) edge = LegacyConnectorJeiPlugin.recipeWindowEdge();
            if (edge <= 0) return;
            Rect2i at = p.legacyconnector$layout().getRect(), border = p.legacyconnector$layout().getRectWithBorder();
            int move = PageSize.atEdge(edge, PageFit.shown(recipe)) - at.getX();
            if (move != 0) p.legacyconnector$place(border.getX() + move, border.getY());
        }
    }

    /** The part of the screen {left, top, right, bottom} JEI may draw these recipes in, given the one it would cut them to. */
    public static int[] clip(List<? extends IRecipeLayoutDrawable<?>> layouts, int left, int top, int right, int bottom) {
        List<int[]> found = new ArrayList<>();
        int[] out = {left, top, right, bottom};
        for (IRecipeLayoutDrawable<?> layout : layouts) {
            Rect2i r = layout.getRect();
            int[] a = PageSpill.area(layout.getRecipe(), r.getX(), r.getY(), r.getWidth(), r.getHeight());
            if (a == null) continue;
            // a recipe scrolled half away ends at the edge of the list, as any other
            int from = r.getY() >= top ? a[1] : top, to = r.getY() + r.getHeight() <= bottom ? a[1] + a[3] : bottom;
            if (to <= from) continue;
            found.add(new int[] {a[0], from, a[2], to - from, Math.max(from, r.getY())});
            out[0] = Math.min(out[0], a[0]);
            out[1] = Math.min(out[1], from);
            out[2] = Math.max(out[2], a[0] + a[2]);
            out[3] = Math.max(out[3], to);
        }
        areas = found;
        return out;
    }

    /** Whether the mouse is on a page past its frame. Not above it: JEI's own buttons are there. */
    public static boolean over(double x, double y) {
        for (int[] a : areas) if (x >= a[0] && x < a[0] + a[2] && y >= a[4] && y < a[1] + a[3]) return true;
        return false;
    }

    public static boolean over(IRecipeLayoutDrawable<?> layout, double x, double y) {
        Rect2i r = layout.getRect();
        int[] a = PageSpill.area(layout.getRecipe(), r.getX(), r.getY(), r.getWidth(), r.getHeight());
        return a != null && x >= a[0] && x < a[0] + a[2] && y >= r.getY() && y < a[1] + a[3];
    }

    static List<Rect2i> areas() {
        List<Rect2i> out = new ArrayList<>();
        for (int[] a : areas) out.add(new Rect2i(a[0], a[1], a[2], a[3]));
        return out;
    }
}
