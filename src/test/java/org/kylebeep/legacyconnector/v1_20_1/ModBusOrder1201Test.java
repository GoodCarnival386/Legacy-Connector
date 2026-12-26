package org.kylebeep.legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.IModBusEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.junit.jupiter.api.Test;

/** A raised priority counts within its own mod only, as on Forge 1.20.1: a mod loaded later still has the last word. */
class ModBusOrder1201Test {
    public static class Other extends Event implements IModBusEvent {}

    private final List<String> calls = new ArrayList<>();

    private Consumer<Event> says(String what) {
        return e -> calls.add(what);
    }

    /** What NeoForge's mod loader does: one priority after the other, each for all mods. */
    private static void postLikeTheModLoader(Event event, IEventBus... mods) {
        for (EventPriority phase : EventPriority.values()) for (IEventBus mod : mods) mod.post(phase, event);
    }

    private static IEventBus bus() {
        return BusBuilder.builder().allowPerPhasePost().build();
    }

    @Test
    void theModLoadedLaterComesLast() {
        IEventBus base = bus(), addon = bus();
        assertTrue(ModBusOrder1201.add(base, EventPriority.NORMAL, false, EntityRenderersEvent.RegisterLayerDefinitions.class, says("base")));
        assertTrue(ModBusOrder1201.add(addon, EventPriority.LOW, false, EntityRenderersEvent.RegisterLayerDefinitions.class, says("addon low")));
        assertTrue(ModBusOrder1201.add(addon, EventPriority.HIGH, false, EntityRenderersEvent.RegisterLayerDefinitions.class, says("addon high")));
        assertTrue(ModBusOrder1201.add(addon, EventPriority.HIGH, false, EntityRenderersEvent.RegisterLayerDefinitions.class, says("addon high 2")));
        postLikeTheModLoader(new EntityRenderersEvent.RegisterLayerDefinitions(), base, addon);
        assertEquals(List.of("base", "addon high", "addon high 2", "addon low"), calls);
        assertFalse(ModBusOrder1201.add(addon, EventPriority.HIGH, false, Other.class, says("no")), "any other event keeps NeoForge's order");
    }
}
