package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import org.junit.jupiter.api.Test;

/** The bundled argo is the release the old games came with (2.25 in Minecraft 1.6.4). */
class ArgoLibraryTest {
    /** The 2.x API the mods were compiled against; argo 3.x has other names for these. */
    @Test
    void theLibraryHasTheGamesMethods() throws Exception {
        Class<?> factories = Class.forName("argo.jdom.JsonNodeFactories");
        Class<?> string = (Class<?>) factories.getMethod("aJsonString", String.class).getReturnType();
        assertEquals("argo.jdom.JsonStringNode", string.getName());
        assertNotNull(factories.getMethod("aJsonNumber", String.class));
        assertNotNull(factories.getMethod("aJsonObject", Map.class));
    }
}
