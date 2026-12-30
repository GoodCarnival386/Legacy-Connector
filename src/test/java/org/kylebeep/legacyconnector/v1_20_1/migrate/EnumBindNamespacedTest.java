package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.Test;

/** The run-time half of a create call made through a mod's own wrapper: the namespaced name it is handed names the constant the loader declared. */
class EnumBindNamespacedTest {
    @Test
    void namespacedNameMapsOntoTheDeclaredField() {
        // EnumExtensions1201.fieldName("twilightforest", "enchanted_forest") declares TWILIGHTFOREST_enchanted_forest
        assertEquals("TWILIGHTFOREST_enchanted_forest", EnumBind.namespacedField("twilightforest:enchanted_forest"));
        assertEquals("MYMOD_a_b", EnumBind.namespacedField("mymod:a/b"));
    }

    /** A mod's constructor hands its plain text on: the loader's list says which declared constant that is, unless two mods use the same text. */
    @Test
    void aPlainNameIsFoundThroughTheLoadersList() {
        var names = java.util.Map.of("a/Rarity\tMYMOD_novel", "novel", "a/Rarity\tMYMOD_x", "x", "a/Rarity\tOTHER_x", "x", "b/Other\tMYMOD_y", "y");
        assertEquals("MYMOD_novel", EnumBind.renamedField(names, "a/Rarity", "novel"));
        assertNull(EnumBind.renamedField(names, "a/Rarity", "x"));
        assertNull(EnumBind.renamedField(names, "a/Rarity", "y"));
        assertNull(EnumBind.renamedField(names, "a/Rarity", null));
    }

    @Test
    void otherNamesHaveNoNamespacedForm() {
        assertNull(EnumBind.namespacedField("NONE"));
        assertNull(EnumBind.namespacedField(":x"));
        assertNull(EnumBind.namespacedField("x:"));
        assertNull(EnumBind.namespacedField(null));
    }
}
