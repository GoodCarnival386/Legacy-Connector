package legacyconnector.v1_7_10.codechicken.nei.event;

import legacyconnector.v1_7_10.codechicken.nei.recipe.GuiRecipeTab;
import legacyconnector.v1_7_10.codechicken.nei.recipe.HandlerInfo;
import legacyconnector.v1_7_10.codechicken.nei.recipe.IRecipeHandler;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.Event;
import java.util.function.Consumer;

/** GTNH NEI: mods tell how their handlers' tabs look. Posted on Forge's bus once, after the mods' NEI plugins. */
public class NEIRegisterHandlerInfosEvent extends Event {
    public void registerHandlerInfo(HandlerInfo info) {
        GuiRecipeTab.handlerMap.put(info.getHandlerName(), info);
    }

    public void registerHandlerInfo(String handlerName, String modName, String modId, Consumer<HandlerInfo.Builder> set) {
        HandlerInfo.Builder builder = new HandlerInfo.Builder(handlerName, modName, modId);
        set.accept(builder);
        registerHandlerInfo(builder.build());
    }

    public void registerHandlerInfo(Class<? extends IRecipeHandler> handler, String modName, String modId, Consumer<HandlerInfo.Builder> set) {
        registerHandlerInfo(handler.getName(), modName, modId, set);
    }
}
