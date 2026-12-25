package org.kylebeep.legacyconnector.v1_12_2.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** A deepslate ore draws the model its mod made for the ore in ModelBakeEvent (#233); one drawn from files keeps its own deepslate picture. */
class TwinOreModels1122Test {
    private static final Map<String, String> LOCATIONS = Map.of("tin_deepslate", "tin");

    @Test
    void aModelMadeByCodeIsShared() {
        var models = new HashMap<>(Map.of("tin", "missing", "tin_deepslate", "missing too"));
        var before = Map.copyOf(models);
        models.put("tin", "made by the mod");
        assertTrue(TwinOreModels1122.share(LOCATIONS, before, models));
        assertEquals("made by the mod", models.get("tin_deepslate"));
    }

    @Test
    void aModelFromFilesIsNot() {
        var models = new HashMap<>(Map.of("tin", "tin in stone", "tin_deepslate", "tin in deepslate"));
        assertFalse(TwinOreModels1122.share(LOCATIONS, Map.copyOf(models), models));
        assertEquals("tin in deepslate", models.get("tin_deepslate"));
    }
}
