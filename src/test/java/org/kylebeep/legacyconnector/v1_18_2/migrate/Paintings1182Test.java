package org.kylebeep.legacyconnector.v1_18_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** The paintings of mods written before {@code #minecraft:placeable} (1.19) are in it. */
class Paintings1182Test {
    @Test
    void onlyModsFromBefore119AreAdded() {
        for (String v : List.of("1.13.2", "1.14.4", "1.15.2", "1.16.5", "1.17.1", "1.18.2")) assertTrue(Paintings1182.beforeTheTag(v), v);
        for (String v : List.of("1.19.2", "1.20.1", "1.12.2", "1.1", "")) assertFalse(Paintings1182.beforeTheTag(v), v);
    }

    @Test
    void aMissingPaintingDoesNotTakeTheTagWithIt() {
        assertEquals("{\"values\":[{\"id\":\"m:a\",\"required\":false}]}", Paintings1182.tag(List.of(ResourceLocation.parse("m:a"))).toString());
    }
}
