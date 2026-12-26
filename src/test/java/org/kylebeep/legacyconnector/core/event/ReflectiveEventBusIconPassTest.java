package org.kylebeep.legacyconnector.core.event;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.annotation.Annotation;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Stitch handlers of earlier icon passes go together, and actions that wait for a listener run with the first one that takes their event. */
class ReflectiveEventBusIconPassTest {
    @Retention(RetentionPolicy.RUNTIME)
    @Target(ElementType.METHOD)
    public @interface Subscribe {}

    public static class Event {}

    public static class TextureStitchEvent extends Event {}

    public static final class Post extends TextureStitchEvent {}

    public static final class Other extends Event {}

    public static final class SubMap {
        final int pass;
        final List<Integer> ran;

        SubMap(int pass, List<Integer> ran) {
            this.pass = pass;
            this.ran = ran;
        }

        @Subscribe
        public void stitched(TextureStitchEvent event) {
            ran.add(pass);
        }
    }

    public static final class Listens {
        int other;

        @Subscribe
        public void other(Other event) {
            other++;
        }
    }

    private final ReflectiveEventBus bus = new ReflectiveEventBus("test-icon-pass", new ReflectiveEventBus.Adapter() {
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
            return false;
        }

        @Override
        public boolean isCanceled(Object event) {
            return false;
        }
    });

    @Test
    void anAtlasPassReplacesTheHandlersOfTheEarlierOnesAndNothingElse() {
        List<Integer> ran = new ArrayList<>();
        Listens listens = new Listens();
        bus.register(listens);
        bus.register(new SubMap(0, ran)); // outside any pass: stays
        for (int pass = 1; pass <= 3; pass++) {
            try (var icons = ReflectiveEventBus.IconPass.atlas()) {
                for (int i = 0; i < 500; i++) bus.register(new SubMap(pass, ran));
            }
        }
        bus.post(new Post());
        assertEquals(501, ran.size());
        assertEquals(0, ran.get(0));
        assertEquals(List.of(3), ran.stream().skip(1).distinct().toList());
        bus.post(new Other());
        assertEquals(1, listens.other);
    }

    @Test
    void anActionWaitsForAListenerOfItsEventOrASuperclass() {
        List<String> ran = new ArrayList<>();
        bus.whenListened(Post.class, () -> ran.add("post"));
        bus.whenListened(Other.class, () -> ran.add("other"));
        bus.register(new Object());
        assertTrue(ran.isEmpty());
        assertFalse(bus.hasListeners(Post.class));
        bus.register(new SubMap(1, new ArrayList<>()));
        assertEquals(List.of("post"), ran);
        assertTrue(bus.hasListeners(Post.class));
        assertFalse(bus.hasListeners(Other.class));
        bus.register(new Listens());
        bus.register(new Listens());
        assertEquals(List.of("post", "other"), ran);
        bus.whenListened(Post.class, () -> ran.add("at once"));
        assertEquals(List.of("post", "other", "at once"), ran);
    }
}
