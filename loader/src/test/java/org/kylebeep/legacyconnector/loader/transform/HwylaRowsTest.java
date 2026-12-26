package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** Waila's API of 1.13.2 to 1.16.5 is the layer's own copy; from 1.17 on the same class names are another API and stay. */
class HwylaRowsTest {
    private static String classOf(String source, String name) {
        return Mc1201Tables.loadChain(ForwardStage.chainFrom(source)).classes.get("mcp/mobius/waila/" + name);
    }

    @Test
    void everyVersionUpTo1165LinksToTheLayersCopy() {
        for (String source : new String[] {"1.13.2", "1.14.4", "1.15.2", "1.16.5"}) {
            assertEquals("org/kylebeep/legacyconnector/compat/hwyla/IRegistrar", classOf(source, "api/IRegistrar"), source);
            assertEquals("org/kylebeep/legacyconnector/compat/hwyla/WailaRenderEvent$Pre", classOf(source, "api/event/WailaRenderEvent$Pre"), source);
        }
        assertNull(classOf("1.17.1", "api/IRegistrar"));
        assertNull(classOf("1.18.2", "api/IRegistrar"));
    }
}
