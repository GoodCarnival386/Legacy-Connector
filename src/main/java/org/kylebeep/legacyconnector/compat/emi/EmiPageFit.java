package org.kylebeep.legacyconnector.compat.emi;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.widget.Bounds;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.client.Minecraft;
import org.kylebeep.legacyconnector.compat.nei.PageFit;

/** {@link PageFit} in EMI: it cuts a page's height to its room, so a page asks for the size it will have there, and draws itself into what it is given. */
final class EmiPageFit {
    /** What EMI's recipe screen leaves free around itself, and has above and below the recipes; its row of work stations. */
    private static final int AROUND = 52, HEAD = 46, STATIONS = 23;
    private static java.lang.reflect.Field most, margin, stations;
    private static boolean unknown;

    private EmiPageFit() {}

    /** How a page of this size is shown on EMI's recipe screen as the window is now. */
    static PageFit expected(EmiRecipeCategory category, int width, int height) {
        return PageFit.in(width, height, 0, room(category));
    }

    static PageFit of(WidgetHolder widgets, int width, int height) {
        return PageFit.in(width, height, widgets.getWidth(), widgets.getHeight());
    }

    private static int room(EmiRecipeCategory category) {
        if (unknown) return 0;
        try {
            if (stations == null) {
                Class<?> config = Class.forName("dev.emi.emi.config.EmiConfig");
                most = config.getField("maximumRecipeScreenHeight");
                margin = config.getField("verticalMargin");
                stations = config.getField("workstationLocation");
            }
            int height = Math.min(most.getInt(null), Minecraft.getInstance().getWindow().getGuiScaledHeight() - AROUND - margin.getInt(null)) - HEAD;
            if (stations.get(null).toString().equals("BOTTOM") && !EmiApi.getRecipeManager().getWorkstations(category).isEmpty()) height -= STATIONS;
            return Math.max(1, height);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            unknown = true; // the page still goes into the room it is given
            return 0;
        }
    }

    /** Where something of the page is in the viewer. */
    static Bounds out(PageFit fit, Bounds page) {
        if (fit.full()) return page;
        int x = Math.round(fit.outX(page.x())), y = Math.round(fit.outY(page.y()));
        return new Bounds(x, y, Math.max(1, Math.round(fit.outX(page.x() + page.width())) - x), Math.max(1, Math.round(fit.outY(page.y() + page.height())) - y));
    }
}
