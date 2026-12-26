package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class LeftOutNoteTest {
    @Test
    void namesTheGameClasses() {
        assertEquals("Left out 1 modified Minecraft class(es), so what the mod changed in them does not happen: net.minecraft.item.ItemFood",
                LegacyJarTransformer.leftOutNote(List.of("wf"), Map.of("wf", "net/minecraft/item/ItemFood")::get));
    }
}
