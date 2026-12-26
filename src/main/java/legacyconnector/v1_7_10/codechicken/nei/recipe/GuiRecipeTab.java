package legacyconnector.v1_7_10.codechicken.nei.recipe;

import java.util.HashMap;
import legacyconnector.v1_7_10.codechicken.nei.Widget;

/** GTNH NEI's tab of a handler. The recipe viewer has tabs of its own and takes the items on them from {@link #handlerMap}. */
public abstract class GuiRecipeTab extends Widget {
    public static HandlerInfo DEFAULT_HANDLER_INFO = new HandlerInfo("Unknown", "Unknown", "Unknown", false, "");
    /** By the handler's class name or overlay id. */
    public static HashMap<String, HandlerInfo> handlerMap = new HashMap<>();

    public static HandlerInfo getHandlerInfo(IRecipeHandler handler) {
        HandlerInfo info = getHandlerInfo(handler.getClass().getName(), handler instanceof TemplateRecipeHandler ? handler.getOverlayIdentifier() : null);
        return info == null ? DEFAULT_HANDLER_INFO : info;
    }

    public static HandlerInfo getHandlerInfo(String name, String name2) {
        HandlerInfo info = handlerMap.get(name);
        return info == null ? handlerMap.get(name2) : info;
    }

    /** NEI reads its own list of handlers here; what the mods put in the map stays. */
    public static void loadHandlerInfo() {
    }
}
