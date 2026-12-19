package org.kylepitcock.legacyconnector.compat.kubejs;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.function.UnaryOperator;
import org.junit.jupiter.api.Test;

/** Golden test: which Forge literals of a 1.20.1 KubeJS script are translated, and which stay. */
class LegacyScriptTagsTest {
    /** The converter's rule for the test: forge:x -> c:x, with one renamed path as the pairs table has. */
    private static final UnaryOperator<String> MAP = id -> id.equals("forge:cobblestone") ? "c:cobblestones" : "c:" + id.substring(6);

    @Test
    void wholeTagLiteralsAreTranslatedAndForgeIdsStay() {
        String[] lines = {
                "                    } else if (result.item.hasOwnProperty('tag')) {",
                "                        if (result.item.tag == \"forge:pollen\") {",
                "    event.custom({ type: 'forge:nbt', item: 'minecraft:stick' }) // forge:pollen in a comment",
                "    event.add('#forge:cobblestone', 'minecraft:stone')",
                "    Ingredient.of(\"#forge:ingots/\" + metal)",
                "    let x = `forge:pollen` /* \"forge:pollen\"",
                "       still a comment 'forge:pollen' */ let y = 'forge:mod_loaded'",
                "    let path = 'kubejs:forge:odd'",
        };
        String[] expected = {
                lines[0],
                "                        if (result.item.tag == \"c:pollen\") {",
                lines[2],
                "    event.add('#c:cobblestones', 'minecraft:stone')",
                lines[4],
                lines[5],
                lines[6],
                lines[7],
        };
        assertEquals(2, LegacyScriptTags.translate("server_scripts:test.js", lines, MAP));
        assertArrayEquals(expected, lines);
    }

    @Test
    void escapedQuotesAndMultiLineTemplatesAreSkipped() {
        String[] lines = {
                "    let s = 'it\\'s forge:pollen', t = `start",
                "forge:pollen`, u = \"forge:pollen\"",
        };
        assertEquals(1, LegacyScriptTags.translate("x.js", lines, MAP));
        assertEquals("forge:pollen`, u = \"c:pollen\"", lines[1]);
        assertEquals("    let s = 'it\\'s forge:pollen', t = `start", lines[0]);
    }

    /** KubeJS's counted ingredient string keeps its count; the tag after it is translated like a whole tag literal. */
    @org.junit.jupiter.api.Test
    void countedIngredientKeepsItsCount() {
        String[] lines = {"event.shaped('a', ['A'], {A: '4x #forge:pollen'}) // '2x forge:pollen' stays: no #", "let n = '2x forge:pollen'"};
        assertEquals(1, LegacyScriptTags.translate("x.js", lines, MAP));
        assertEquals("event.shaped('a', ['A'], {A: '4x #c:pollen'}) // '2x forge:pollen' stays: no #", lines[0]);
        assertEquals("let n = '2x forge:pollen'", lines[1]);
    }
}
