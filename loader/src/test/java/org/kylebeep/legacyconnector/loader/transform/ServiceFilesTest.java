package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** A service file line whose class the jar lacks would give the jar's module that class's package. */
class ServiceFilesTest {
    private static final String SERVICES = "META-INF/services/";

    private static byte[] text(String text) {
        return text.getBytes(StandardCharsets.UTF_8);
    }

    @Test
    void linesWithoutTheirClassAreLeftOut() {
        Map<String, byte[]> files = new LinkedHashMap<>();
        byte[] whole = text("# ours\nmod.Whole\n"), config = text("absent.Config");
        files.put(SERVICES + "javax.annotation.processing.Processor", text("com.llamalad7.mixinextras.ap.MixinExtrasAP"));
        files.put(SERVICES + "mod.Mixed", text("mod.Whole # kept\r\nabsent.Gone\r\n9invalid.Provider\r\n"));
        files.put(SERVICES + "mod.Whole", whole);
        files.put("data/mod/absent.txt", config);
        List<String> notes = new ArrayList<>();

        ServiceFiles.dropDangling(files, Set.of("mod/Whole.class", "mod/moved/mixinextras/ap/MixinExtrasAP.class"), notes);

        assertEquals(Set.of(SERVICES + "mod.Mixed", SERVICES + "mod.Whole", "data/mod/absent.txt"), files.keySet());
        assertEquals("mod.Whole # kept\n", new String(files.get(SERVICES + "mod.Mixed"), StandardCharsets.UTF_8));
        assertSame(whole, files.get(SERVICES + "mod.Whole"));
        assertSame(config, files.get("data/mod/absent.txt"));
        assertEquals(1, notes.size());
        assertTrue(notes.get(0).endsWith("com.llamalad7.mixinextras.ap.MixinExtrasAP, absent.Gone, 9invalid.Provider"), notes.get(0));
    }

    @Test
    void wholeFilesAreNotTouched() {
        Map<String, byte[]> files = new LinkedHashMap<>(Map.of(SERVICES + "mod.Whole", text("mod.Whole")));
        List<String> notes = new ArrayList<>();
        ServiceFiles.dropDangling(files, Set.of("mod/Whole.class"), notes);
        assertEquals(1, files.size());
        assertTrue(notes.isEmpty());
    }
}
