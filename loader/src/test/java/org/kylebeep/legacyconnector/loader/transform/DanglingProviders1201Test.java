package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** A service file line whose class the jar lacks would give the jar's module that class's package. */
class DanglingProviders1201Test {
    private static final String SERVICES = "META-INF/services/";

    private static byte[] text(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    @Test
    void linesWithoutTheirClassAreLeftOut() {
        Map<String, byte[]> files = new LinkedHashMap<>();
        byte[] whole = text("# ours\nmod.Whole\n"), config = text("absent.Config");
        files.put(SERVICES + "javax.annotation.processing.Processor", text("com.llamalad7.mixinextras.ap.MixinExtrasAP"));
        files.put(SERVICES + "mod.Mixed", text("mod.Whole # kept\r\nabsent.Gone\r\n"));
        files.put(SERVICES + "mod.Whole", whole);
        files.put("data/mod/absent.txt", config);

        List<String> dropped = Forge1201Transformer.dropDanglingProviders(files, Set.of("mod.Whole")::contains);

        assertEquals(List.of("com.llamalad7.mixinextras.ap.MixinExtrasAP", "absent.Gone"), dropped);
        assertEquals(Set.of(SERVICES + "mod.Mixed", SERVICES + "mod.Whole", "data/mod/absent.txt"), files.keySet());
        assertEquals("mod.Whole # kept\n", new String(files.get(SERVICES + "mod.Mixed"), StandardCharsets.UTF_8));
        assertSame(whole, files.get(SERVICES + "mod.Whole"));
        assertSame(config, files.get("data/mod/absent.txt"));
    }
}
