package org.kylebeep.legacyconnector.core.event;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.Event;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.EventBus;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.EventPriority;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import org.junit.jupiter.api.Test;

/** An event knows the priority whose listeners it is with, and its list of listeners says where each priority starts. */
class EventPhase1122Test {
    public static class Passing extends Event {}

    public static class Watcher {
        final List<EventPriority> seen = new ArrayList<>();

        @SubscribeEvent(priority = EventPriority.LOWEST)
        public void last(Passing e) {
            seen.add(e.getPhase());
        }

        @SubscribeEvent(priority = EventPriority.HIGHEST)
        public void first(Passing e) {
            seen.add(e.getPhase());
        }

        @SubscribeEvent
        public void middle(Passing e) {
            seen.add(e.getPhase());
        }
    }

    @Test
    void theEventKnowsItsPhase() {
        EventBus bus = new EventBus();
        Watcher watcher = new Watcher();
        bus.register(watcher);
        Passing event = new Passing();
        bus.post(event);
        bus.post(event);
        List<EventPriority> once = List.of(EventPriority.HIGHEST, EventPriority.NORMAL, EventPriority.LOWEST), both = new ArrayList<>(once);
        both.addAll(once);
        assertEquals(both, watcher.seen);
    }
}
