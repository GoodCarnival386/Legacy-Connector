package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

class CuriosSlots1201Test {
    @Test
    void thePlayerGetsTheSlotsTranslatedModsAskedFor() {
        Map<String, Supplier<byte[]>> out = new HashMap<>();
        CuriosSlots1201.contribute(out, Map.of("charm", Set.of("oldmod", "nativemod"), "scroll", Set.of("oldmod"), "belt", Set.of("nativemod")), "oldmod"::equals);
        assertEquals("{\"entities\":[\"minecraft:player\"],\"slots\":[\"charm\",\"scroll\"]}",
                new String(out.get("data/legacyconnector/curios/entities/registered_by_message.json").get(), StandardCharsets.UTF_8));
    }

    @Test
    void noFileWhenOnlyNativeModsSentMessages() {
        Map<String, Supplier<byte[]>> out = new HashMap<>();
        CuriosSlots1201.contribute(out, Map.of("belt", Set.of("nativemod")), "oldmod"::equals);
        assertTrue(out.isEmpty());
    }
}
