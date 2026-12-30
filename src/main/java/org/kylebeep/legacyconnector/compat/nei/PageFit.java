package org.kylebeep.legacyconnector.compat.nei;

import com.google.common.collect.MapMaker;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.client.gui.GuiGraphics;

/**
 * How a page larger than the room its viewer has for one is shown: smaller, all of it, with its slots and the mouse. NEI and the old JEI had pages that
 * went over the edge of a small window; under a list and a search field that part could not be seen or clicked. {@code left} and {@code top}: where the
 * page starts in its room.
 */
public record PageFit(float scale, float left, float top) {
    public static final PageFit FULL = new PageFit(1, 0, 0);
    /** By recipe (the object itself), how the page JEI laid out last for it is shown: JEI asks for a category's size only. */
    private static final Map<Object, PageFit> SHOWN = new MapMaker().weakKeys().makeMap();
    private static final ThreadLocal<Boolean> WHOLE = ThreadLocal.withInitial(() -> false);

    /** {@code width}, {@code height}: what the page needs. A room of 0 or less is one the viewer did not say. */
    public static PageFit in(int width, int height, int roomWidth, int roomHeight) {
        float scale = 1;
        if (roomWidth > 0) scale = Math.min(scale, roomWidth / (float) width);
        if (roomHeight > 0) scale = Math.min(scale, roomHeight / (float) height);
        if (scale >= 1) return FULL;
        return new PageFit(scale, roomWidth > 0 ? (roomWidth - width * scale) / 2 : 0, 0);
    }

    public boolean full() {
        return this.equals(FULL);
    }

    /** A length of the page in the viewer. */
    public int size(int length) {
        return full() ? length : Math.max(1, (int) Math.ceil(length * scale - 0.001F));
    }

    /** A place of the viewer in the page (the mouse). */
    public int x(double viewer) {
        return (int) Math.floor((viewer - left) / scale);
    }

    public int y(double viewer) {
        return (int) Math.floor((viewer - top) / scale);
    }

    /** A place of the page in the viewer. */
    public float outX(int page) {
        return left + page * scale;
    }

    public float outY(int page) {
        return top + page * scale;
    }

    /** From here to the {@code popPose} drawing is in the page's own pixels; the page's room starts at ({@code x}, {@code y}). */
    public void push(GuiGraphics graphics, float x, float y) {
        graphics.pose().pushPose();
        graphics.pose().translate(x + left, y + top, 0);
        if (scale != 1) graphics.pose().scale(scale, scale, 1);
    }

    public void push(GuiGraphics graphics) {
        push(graphics, 0, 0);
    }

    public static void show(Object recipe, PageFit fit) {
        if (fit.full()) SHOWN.remove(recipe);
        else SHOWN.put(recipe, fit);
    }

    public static PageFit shown(Object recipe) {
        return WHOLE.get() ? FULL : SHOWN.getOrDefault(recipe, FULL);
    }

    /** For a recipe a mod draws on its own screen: it has the room the mod gives it. */
    public static <T> T whole(Supplier<T> work) {
        boolean before = WHOLE.get();
        WHOLE.set(true);
        try {
            return work.get();
        } finally {
            WHOLE.set(before);
        }
    }

    public static boolean isWhole() {
        return WHOLE.get();
    }
}
