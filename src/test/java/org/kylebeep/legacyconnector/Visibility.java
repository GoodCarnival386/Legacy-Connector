package org.kylebeep.legacyconnector;

import java.util.function.Consumer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingEvent.LivingVisibilityEvent;

/** A modern mod's handler that says from how far a mob notices somebody, for the time of a test. */
public final class Visibility {
    public interface Check {
        void run() throws ReflectiveOperationException;
    }

    private Visibility() {}

    public static void with(Consumer<LivingVisibilityEvent> handler, Check check) throws ReflectiveOperationException {
        var bus = NeoForge.EVENT_BUS;
        var shutdown = bus.getClass().getDeclaredField("shutdown");
        shutdown.setAccessible(true);
        boolean wasShutDown = shutdown.getBoolean(bus);
        bus.start(); // the game starts it once the mods are loaded
        bus.addListener(LivingVisibilityEvent.class, handler);
        try {
            check.run();
        } finally {
            bus.unregister(handler);
            shutdown.setBoolean(bus, wasShutDown);
        }
    }
}
