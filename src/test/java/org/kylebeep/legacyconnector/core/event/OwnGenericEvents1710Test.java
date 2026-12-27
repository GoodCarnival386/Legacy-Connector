package org.kylebeep.legacyconnector.core.event;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.Event;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.EventBus;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.SubscribeEvent;
import org.junit.jupiter.api.Test;

/** A 1.7.10 mod's own events with a type parameter reach the handlers of their type (the mod patched that into FML's handler class). */
public class OwnGenericEvents1710Test {
    public interface Typed<T> {
        Type getGenericType();
    }

    public static class Attach<T> extends Event implements Typed<T> {
        private final Class<T> type;

        public Attach(Class<T> type) {
            this.type = type;
        }

        @Override
        public Type getGenericType() {
            return type;
        }
    }

    public static class Sub<T> extends Attach<T> {
        public Sub(Class<T> type) {
            super(type);
        }
    }

    /** A type parameter that says nothing about itself: every handler gets it, as before. */
    public static class Untold<T> extends Event {}

    public static class Handlers {
        final List<String> got = new ArrayList<>();

        @SubscribeEvent
        public void text(Attach<String> e) {
            got.add("text");
        }

        @SubscribeEvent
        public void number(Attach<Integer> e) {
            got.add("number");
        }

        @SubscribeEvent
        public void any(Attach<?> e) {
            got.add("any");
        }

        @SubscribeEvent
        public void untold(Untold<Integer> e) {
            got.add("untold");
        }
    }

    private static List<String> post(Event event) {
        var handlers = new Handlers();
        var bus = new EventBus();
        bus.register(handlers);
        bus.post(event);
        return handlers.got.stream().sorted().toList();
    }

    @Test
    void aHandlerGetsTheEventsOfItsType() {
        assertEquals(List.of("any", "text"), post(new Attach<>(String.class)));
        assertEquals(List.of("any", "number"), post(new Sub<>(Integer.class)));
        assertEquals(List.of("any"), post(new Attach<>(Long.class)));
    }

    @Test
    void anEventThatDoesNotSayItsTypeGoesToAll() {
        assertEquals(List.of("untold"), post(new Untold<String>()));
    }
}
