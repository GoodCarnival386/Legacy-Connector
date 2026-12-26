package legacyconnector.v1_7_10.codechicken.nei;

import java.util.HashMap;
import java.util.Map;
import legacyconnector.v1_7_10.codechicken.nei.api.IBookmarkContainerHandler;
import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;

/** GTNH NEI: which GUI classes have a handler for bookmarked items. */
public class BookmarkContainerInfo {
    private static final Map<Class<? extends GuiContainer>, IBookmarkContainerHandler> HANDLERS = new HashMap<>();

    public static void registerBookmarkContainerHandler(Class<? extends GuiContainer> gui, IBookmarkContainerHandler handler) {
        HANDLERS.put(gui, handler);
    }

    public static boolean hasBookmarkContainerHandler(Class<? extends GuiContainer> gui) {
        return HANDLERS.containsKey(gui);
    }

    public static IBookmarkContainerHandler getBookmarkContainerHandler(GuiContainer gui) {
        return gui == null ? null : HANDLERS.get(gui.getClass());
    }
}
