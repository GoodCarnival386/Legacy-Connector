package org.kylebeep.legacyconnector.fabric.v1_16_5;

import net.fabricmc.fabric.api.event.Event;
import net.fabricmc.fabric.api.event.EventFactory;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.MinecraftServer;

/** Fabric API 1.16.5's {@code ServerStartCallback}, called as a server starts: now {@code ServerLifecycleEvents.SERVER_STARTING}. */
public interface LegacyServerStartCallback {
    Event<LegacyServerStartCallback> EVENT = Events.create();

    void onStartServer(MinecraftServer server);

    final class Events {
        private Events() {}

        private static Event<LegacyServerStartCallback> create() {
            Event<LegacyServerStartCallback> event = EventFactory.createArrayBacked(LegacyServerStartCallback.class, listeners -> server -> {
                for (LegacyServerStartCallback listener : listeners) listener.onStartServer(server);
            });
            ServerLifecycleEvents.SERVER_STARTING.register(server -> event.invoker().onStartServer(server));
            return event;
        }
    }
}
