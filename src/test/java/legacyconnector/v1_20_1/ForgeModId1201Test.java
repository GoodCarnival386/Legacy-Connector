package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/**
 * Forge 1.20.1's mod list answers for Forge itself under {@code "forge"} (mod file, container, isLoaded); NeoForge has that mod as {@code "neoforge"}.
 * A legacy lookup of {@code "forge"} finds NeoForge's (a conduit bundle's static initializer read Forge's mod info and failed on null).
 */
class ForgeModId1201Test {
    @Test
    void forgeIsNeoForge() {
        assertEquals("neoforge", ForgeApiTail1201.forgeModId("forge"));
    }

    @Test
    void otherIdsStay() {
        assertEquals("neoforge", ForgeApiTail1201.forgeModId("neoforge"));
        assertEquals("forgeendertech", ForgeApiTail1201.forgeModId("forgeendertech"));
        assertEquals("Forge", ForgeApiTail1201.forgeModId("Forge"));
        assertNull(ForgeApiTail1201.forgeModId(null));
    }
}
