package org.kylepitcock.legacyconnector.core.client;

import java.util.function.BiConsumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;

/**
 * The moment a container screen has drawn the dark background behind itself and nothing of its own yet. Up to 1.20 Forge posted its background
 * event there for every screen; NeoForge 1.21.1 posts {@code ScreenEvent.BackgroundRendered} from {@code Screen.renderBackground} only, which
 * container screens (inventory, creative inventory, chests) replace without posting it. Only the legacy layer is told, not the NeoForge bus:
 * modern mods keep the events they know. Costs a null check per frame while nobody asked for it.
 */
public final class ContainerBackgrounds {
    private static volatile BiConsumer<Screen, GuiGraphics> listener;

    private ContainerBackgrounds() {}

    public static synchronized void listen(BiConsumer<Screen, GuiGraphics> added) {
        var before = listener;
        listener = before == null ? added : before.andThen(added);
    }

    /** Called by the mixin on the container screen, after the dark background and before the container's own picture. */
    public static void drawn(Screen screen, GuiGraphics graphics) {
        var l = listener;
        if (l != null) l.accept(screen, graphics);
    }
}
