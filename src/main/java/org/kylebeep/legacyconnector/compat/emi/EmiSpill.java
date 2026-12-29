package org.kylebeep.legacyconnector.compat.emi;

import dev.emi.emi.api.widget.Bounds;
import java.util.ArrayList;
import java.util.List;
import org.kylebeep.legacyconnector.compat.nei.PageSpill;

/** {@link PageSpill} on EMI's recipe screen, which draws it but takes no mouse there and puts its item list on it. */
public final class EmiSpill {
    private EmiSpill() {}

    static List<Bounds> areas(Object screen) {
        List<Bounds> out = new ArrayList<>();
        for (EmiInside.Shown p : EmiInside.shown(screen)) {
            int[] a = PageSpill.area(p.recipe(), p.x(), p.y(), p.width(), p.height());
            if (a != null) out.add(new Bounds(a[0], a[1], a[2], a[3]));
        }
        return out;
    }

    /** A page whose window has to end where NEI's did. */
    interface AtEdge {
        /** Where it starts, given the right side of EMI's window; {@code x} when it stands as any other. */
        int startsAt(int x, int edge);
    }

    /** Where EMI's window shows a recipe it would have at {@code x}. {@code left}, {@code width}: the row of the recipe, 8 pixels inside the window. */
    public static int place(Object recipe, int x, int left, int width) {
        return recipe instanceof AtEdge page ? page.startsAt(x, left + width + 8) : x;
    }

    public static boolean over(Object screen, double x, double y) {
        for (Bounds b : areas(screen)) if (b.contains((int) x, (int) y)) return true;
        return false;
    }
}
