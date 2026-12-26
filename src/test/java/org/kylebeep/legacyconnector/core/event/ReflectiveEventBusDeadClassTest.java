package org.kylebeep.legacyconnector.core.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.lang.annotation.Annotation;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import org.junit.jupiter.api.Test;

/** The bus of the 1.7.10 and 1.12.2 families: a handler whose class can never be initialized is removed at once, any other failing one is not. */
class ReflectiveEventBusDeadClassTest {
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.METHOD)
    private @interface Subscribe {}

    private record Jump() {}

    private static final class Broken {
        static final Object VALUE = java.util.Objects.requireNonNull(null, "not there");
    }

    private static final class Dead {
        int calls;

        @Subscribe
        private void on(Jump jump) {
            calls++;
            Broken.VALUE.hashCode();
        }
    }

    private static final class Failing {
        int calls;

        @Subscribe
        private void on(Jump jump) {
            calls++;
            throw new IllegalStateException("now and then");
        }
    }

    @Test
    void onlyTheHandlerThatCanNeverWorkIsRemoved() {
        var bus = new ReflectiveEventBus("test-dead", new ReflectiveEventBus.Adapter() {
            @Override
            public Class<? extends Annotation> subscribeAnnotation() {
                return Subscribe.class;
            }

            @Override
            public Class<?> eventBaseClass() {
                return Jump.class;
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
        });
        Dead dead = new Dead();
        Failing failing = new Failing();
        bus.register(dead);
        bus.register(failing);
        for (int i = 0; i < 5; i++) bus.post(new Jump());
        assertEquals(1, dead.calls);
        assertEquals(5, failing.calls);
        bus.unregister(failing);
        assertFalse(bus.hasListeners(Jump.class));
    }
}
