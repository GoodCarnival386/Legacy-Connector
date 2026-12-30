package org.kylebeep.legacyconnector.compat.jei;

import com.google.common.collect.ImmutableList;
import java.awt.Rectangle;
import java.util.List;
import legacyconnector.v1_12_2.mezz.jei.input.ClickedIngredient;
import net.minecraft.client.gui.components.EditBox;

/** What JEI 4's (1.12.2) own classes tell mods about the ingredient list, asked of the viewer that runs ({@link Jei1122Host#viewer}). */
public final class Jei1122Overlay {
    /** How far around the mouse an ingredient's place is looked for: larger than any slot of the list. */
    private static final int REACH = 64;

    private Jei1122Overlay() {}

    private static Jei1122Viewer viewer() {
        return Jei1122Host.viewer;
    }

    /** What the search leaves in the list, on all pages. */
    public static ImmutableList<Object> filtered() {
        var v = viewer();
        return v == null ? ImmutableList.of() : v.filtered();
    }

    /** What the shown page holds. */
    public static ImmutableList<Object> visible() {
        var v = viewer();
        return v == null ? ImmutableList.of() : v.visible();
    }

    /** Whether the player's list may show the ingredient (no mod and not the player hid it). */
    static boolean shown(Object ingredient) {
        var v = viewer();
        return v == null || ingredient == null || v.shows(ingredient);
    }

    // ------------------------------------------------------------------ the list and the bookmarks

    public static boolean listDisplayed() {
        var v = viewer();
        return v != null && v.listDisplayed();
    }

    public static Object listUnderMouse() {
        var v = viewer();
        return v == null ? null : v.listUnderMouse();
    }

    /** The list's ingredient at a position; cheat mode may take it. */
    public static ClickedIngredient<?> listUnderMouse(int mouseX, int mouseY) {
        var v = viewer();
        var clicked = v == null ? null : v.listAt(mouseX, mouseY);
        if (clicked != null) clicked.setAllowsCheating();
        return clicked;
    }

    static ClickedIngredient<?> bookmarkUnderMouse(int mouseX, int mouseY) {
        var v = viewer();
        return v == null ? null : v.bookmarkAt(mouseX, mouseY);
    }

    @FunctionalInterface
    public interface Hit {
        boolean test(int x, int y) throws ReflectiveOperationException;
    }

    /** The rectangle around a position of which only "is it inside" can be asked, or null when the position is outside. */
    public static Rectangle area(Hit hit, int x, int y) throws ReflectiveOperationException {
        if (!hit.test(x, y)) return null;
        int left = x, right = x + 1, top = y, bottom = y + 1;
        while (x - left < REACH && hit.test(left - 1, y)) left--;
        while (right - x < REACH && hit.test(right, y)) right++;
        while (y - top < REACH && hit.test(x, top - 1)) top--;
        while (bottom - y < REACH && hit.test(x, bottom)) bottom++;
        return new Rectangle(left, top, right - left, bottom - top);
    }

    /** The drag of an ingredient onto a screen's slots, for the mods that ask about it. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    static legacyconnector.v1_12_2.mezz.jei.gui.ghost.GhostIngredientDrag<?> drag(legacyconnector.v1_12_2.mezz.jei.api.gui.IGhostIngredientHandler<?> handler, List<?> targets, Object ingredient) {
        legacyconnector.v1_12_2.mezz.jei.api.ingredients.IIngredientRenderer renderer = Jei1122Host.Helpers.INGREDIENTS.getIngredientRenderer(ingredient);
        Rectangle origin = null;
        var window = net.minecraft.client.Minecraft.getInstance();
        if (viewer() != null && window != null) {
            int x = (int) (window.mouseHandler.xpos() * window.getWindow().getGuiScaledWidth() / window.getWindow().getScreenWidth());
            int y = (int) (window.mouseHandler.ypos() * window.getWindow().getGuiScaledHeight() / window.getWindow().getScreenHeight());
            var clicked = listUnderMouse(x, y);
            if (clicked != null) origin = clicked.getArea();
        }
        return new legacyconnector.v1_12_2.mezz.jei.gui.ghost.GhostIngredientDrag(handler, targets, renderer, ingredient, origin);
    }

    // ------------------------------------------------------------------ search

    /** The text while no viewer runs. */
    private static String waitingText = "";

    public static String filterText() {
        var v = viewer();
        return v == null ? waitingText : v.searchText();
    }

    public static void filterText(String text) {
        var v = viewer();
        if (v == null) waitingText = text;
        else v.searchText(text);
    }

    /** The viewer that ran has ended (a world was left): its list goes with it. */
    static void ended() {
        if (viewer() instanceof Jei1122OnJei jei) jei.ended();
    }

    /** The list's search field, or null when it is not found. */
    public static EditBox searchField() {
        var v = viewer();
        return v == null ? null : v.searchField();
    }

    // ------------------------------------------------------------------ switches

    public static boolean toggle(String getter, boolean otherwise) {
        var v = viewer();
        return v == null ? otherwise : v.toggle(getter, otherwise);
    }

    public static void switchToggle(String method) {
        var v = viewer();
        if (v != null) v.switchToggle(method);
    }

    /** A mod id as tooltips show the mod's name, or null when they show none. Before a viewer runs: blue and italic, the default of JEI 4 and of the modern JEI. */
    public static String formattedModName(String modId) {
        String standard = "\u00a79\u00a7o" + modId;
        var v = viewer();
        return v == null ? standard : v.formattedModName(modId, standard);
    }

    /** Starts the viewer again, which asks every plugin again. One that has not started yet will do that anyway. */
    public static void restart() {
        var v = viewer();
        if (v != null) v.restart();
    }
}
