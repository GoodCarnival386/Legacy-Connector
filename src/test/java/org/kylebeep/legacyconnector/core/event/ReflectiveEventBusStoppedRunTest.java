package org.kylebeep.legacyconnector.core.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.annotation.Annotation;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.worldgen.StoppedRun;

/** A generator posts an event and its run ends in a handler's write: the handler has not failed. */
class ReflectiveEventBusStoppedRunTest {
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.METHOD)
    private @interface Subscribe {}

    private static final class Event {}

    private static final StoppedRun STOP = new StoppedRun("the run");

    private static final class Builder {
        @Subscribe
        private void onEvent(Event event) {
            throw STOP;
        }
    }

    @Test
    void theStopGoesToThePosterAndCountsAsNoFailure() {
        var adapter = new ReflectiveEventBus.Adapter() {
            @Override
            public Class<? extends Annotation> subscribeAnnotation() {
                return Subscribe.class;
            }

            @Override
            public Class<?> eventBaseClass() {
                return Event.class;
            }

            @Override
            public int priority(Annotation subscribe) {
                return 0;
            }

            @Override
            public boolean receiveCanceled(Annotation subscribe) {
                return true;
            }

            @Override
            public boolean isCanceled(Object event) {
                return false;
            }

            @Override
            public Object currentOwnerToken() {
                return null;
            }
        };
        var bus = new ReflectiveEventBus("test-stopped-run", adapter);
        int[] failures = {0};
        bus.onFailure((event, listeners, index, failure) -> failures[0]++);
        bus.register(new Builder());
        // a thousand failures in a row would remove the handler
        for (int i = 0; i < 1001; i++) assertSame(STOP, assertThrows(StoppedRun.class, () -> bus.post(new Event())));
        assertEquals(0, failures[0]);
        assertEquals(1, bus.listenersFor(Event.class).size());
    }
}
