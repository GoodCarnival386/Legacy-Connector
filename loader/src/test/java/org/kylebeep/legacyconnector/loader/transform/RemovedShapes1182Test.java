package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

/**
 * 1.18.2 members and classes 1.21.1 lacks that stopped a mod: {@code ChatListener} (MCA's voice crashed the villager screen) and
 * {@code LocationPredicate.Builder.setStructure} (Fish of Thieves, in a class initialiser), {@code hasPresetEditor} (Fog Overrides).
 */
class RemovedShapes1182Test {
    @Test
    void theyHaveRows() throws Exception {
        assertTrue(table("mc-classes.tsv").contains("net/minecraft/client/gui/chat/ChatListener\t"));
        assertTrue(table("mc-calls.tsv").contains("\tsetStructure\t"));
        assertTrue(table("mc-calls.tsv").contains("\thasPresetEditor\t"));
    }

    private String table(String file) throws Exception {
        try (var in = getClass().getResourceAsStream("/legacyconnector/forward/1.18.2/" + file)) {
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
