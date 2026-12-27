package org.kylebeep.legacyconnector.compat.kubejs.old;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.compat.kubejs.old.ScriptAge.Kind;

/** Which script is an old one; a script for 1.21.1 must never be taken for one. */
class ScriptAgeTest {
    private static Kind judge(String script) {
        return ScriptAge.judge(script.split("\n", -1), "").kind();
    }

    @Test
    void scriptsOfEachOlderGenerationAreOld() {
        assertEquals(Kind.OLD, judge("onEvent('recipes', event => {\n  event.remove({output: 'minecraft:stick'})\n})"));
        assertEquals(Kind.OLD, judge("events.listen('server.datapack.recipes', function (event) {\n})"));
        assertEquals(Kind.OLD, judge("JEIEvents.hideItems(event => {\n  event.hide('minecraft:dirt')\n})"));
        assertEquals(Kind.OLD, judge("ServerEvents.recipes(event => {\n  event.shapeless('minecraft:stick', ['#forge:rods/wooden'])\n})"));
        assertEquals(Kind.OLD, judge("ItemEvents.tooltip(event => {\n  event.add('minecraft:dirt', 'text')\n})"));
    }

    @Test
    void scriptsFor1211AreNot() {
        assertEquals(Kind.NEW, judge("RecipeViewerEvents.removeEntries('item', event => {\n  event.remove('minecraft:dirt')\n})"));
        assertEquals(Kind.NEW, judge("ItemEvents.modifyTooltips(event => {\n  event.add('minecraft:dirt', 'text')\n})"));
    }

    @Test
    void aBlockStateIsNoItemWithComponents() {
        assertEquals(Kind.OLD, judge("onEvent('x', event => {\n  event.set('minecraft:lever[face=floor,powered=true]')\n})"));
        assertEquals(Kind.NEW, judge("ServerEvents.recipes(event => {\n  event.shapeless(\"minecraft:stick[custom_name='1']\", ['minecraft:dirt'])\n})"));
        assertEquals(Kind.NEW, judge("ServerEvents.recipes(event => {\n  event.shapeless('minecraft:shears[damage=5]', ['minecraft:dirt'])\n})"));
    }

    @Test
    void whatEveryVersionUnderstandsIsNeutral() {
        assertEquals(Kind.NEUTRAL, judge("ServerEvents.recipes(event => {\n  event.shapeless('minecraft:stick', ['minecraft:dirt'])\n})"));
    }

    @Test
    void namesInCommentsAreNoEvidence() {
        assertEquals(Kind.NEUTRAL, judge("// was: onEvent('recipes', e => {})\n/* JEIEvents.hideItems */\nServerEvents.recipes(event => {})"));
    }

    @Test
    void theFirstLineCommentDecides() {
        String[] script = "ServerEvents.recipes(event => {})".split("\n");
        assertEquals(Kind.OLD, ScriptAge.judge(script, "old").kind());
        assertEquals(Kind.NEW, ScriptAge.judge("onEvent('recipes', e => {})".split("\n"), "new").kind());
    }

    @Test
    void neutralFilesFollowTheirFolder() {
        assertTrue(ScriptAge.inOldScope(Kind.NEUTRAL, true));
        assertFalse(ScriptAge.inOldScope(Kind.NEUTRAL, false));
        assertFalse(ScriptAge.inOldScope(Kind.NEW, true));
        assertFalse(ScriptAge.inOldScope(Kind.UNCLEAR, true));
        assertTrue(ScriptAge.inOldScope(Kind.OLD, true));
    }
}
