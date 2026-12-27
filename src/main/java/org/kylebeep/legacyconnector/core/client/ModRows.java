package org.kylebeep.legacyconnector.core.client;

import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;
import net.minecraft.client.Minecraft;

/**
 * Forge's {@code GuiIngameForge} (1.7.10 to 1.12.2) placed its own hearts, armour, food and bubbles by the {@code left_height} and {@code right_height} that
 * mods read and raise, so a handler that added to them moved the rows after it. The modern game counts for itself: what a handler adds is added there too.
 * The room of the rows themselves is counted by both ({@link LegacyHudRows}) and not handed on.
 */
public final class ModRows {
    private ModRows() {}

    /** The elements Forge drew before a status row, and the rows. The hotbar and the experience bar came after them, but come before them today. */
    private static final Set<String> BEFORE_ROWS = Set.of("ALL", "HELMET", "PORTAL", "VIGNETTE", "CROSSHAIRS", "HEALTH", "ARMOR", "FOOD", "HEALTHMOUNT", "AIR");

    /** Posts an element's event; the answer is the event's. */
    public static boolean post(String element, IntSupplier left, IntSupplier right, BooleanSupplier event) {
        var game = Minecraft.getInstance();
        if (game == null || game.gui == null || !BEFORE_ROWS.contains(element)) return event.getAsBoolean();
        int l = left.getAsInt(), r = right.getAsInt();
        try {
            return event.getAsBoolean();
        } finally {
            game.gui.leftHeight += left.getAsInt() - l;
            game.gui.rightHeight += right.getAsInt() - r;
        }
    }
}
