package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;

/** The cross-version part of the translation key is the same text in every launch (an enum constant's hash code is not). */
class CrossVersionFitKeyTest {
    @Test
    void theKeyIsTheSameInEveryJvm() {
        Map<String, LegacyVersion> owners = new HashMap<>();
        owners.put("b/Two", LegacyVersion.V1_12_2);
        owners.put("a/One", LegacyVersion.V1_7_10);
        // a value written down, not one computed here twice: two calls in one JVM agree with an identity hash too
        assertEquals("ff379e3f4bc0c74d", CrossVersionFit.ownersKey(owners));
        var result = new CrossVersionFit.Result(Set.of(), owners, List.of(), Set.of(), new CrossVersionFit.Classes(Map.of()), Map.of());
        assertTrue(result.fingerprint().endsWith("|ff379e3f4bc0c74d"), result.fingerprint());
    }

    @Test
    void anotherOwnerChangesTheKey() {
        assertNotEquals(CrossVersionFit.ownersKey(Map.of("a/One", LegacyVersion.V1_7_10)), CrossVersionFit.ownersKey(Map.of("a/One", LegacyVersion.V1_12_2)));
    }
}
