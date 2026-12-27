package org.kylebeep.legacyconnector.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** Only a type that came after the maps were built is answered from the live map, and always with what is in it now. */
class LiveRenderersTest {
    @Test
    void aLateTypeIsAnsweredFromTheLiveMap() {
        Object golem = new Object();
        Object pig = new Object();
        Map<Object, String> live = new HashMap<>(Map.of(pig, "pig", golem, "golem"));
        assertNull(LiveRenderers.of(live, golem));
        LiveRenderers.changed(golem);
        assertEquals("golem", LiveRenderers.of(live, golem));
        assertNull(LiveRenderers.of(live, pig), "the others are left to whoever answers");
        live.put(golem, "after a reload");
        assertEquals("after a reload", LiveRenderers.of(live, golem));
        live.remove(golem);
        assertNull(LiveRenderers.of(live, golem));
    }
}
