package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.common.collect.ImmutableMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

/**
 * Loss row 12 (1.16.5): a renderer bound after the dispatcher built its map joins the live map; before the build, or when the map already has one for
 * the type, nothing is built (the reload builds it from the provider map).
 */
class LateRenderers1165Test {
    @Test
    void aLateRendererJoinsTheBuiltMap() {
        Map<String, String> built = ImmutableMap.of("pig", "pig renderer");
        Map<String, String> next = LateRenderers1165.with(built, "mod:golem", () -> "golem renderer");
        assertEquals(Map.of("pig", "pig renderer", "mod:golem", "golem renderer"), next);
        assertEquals("pig", next.keySet().iterator().next(), "the built renderers keep their order");
    }

    @Test
    void nothingIsBuiltBeforeTheReloadOrTwice() {
        AtomicInteger made = new AtomicInteger();
        assertNull(LateRenderers1165.with(ImmutableMap.of(), "mod:golem", () -> "x" + made.incrementAndGet()), "not built yet: the reload builds it");
        assertNull(LateRenderers1165.with(ImmutableMap.of("mod:golem", "built by the reload"), "mod:golem", () -> "x" + made.incrementAndGet()));
        assertEquals(0, made.get(), "the provider is not asked when nothing is added");
    }
}
