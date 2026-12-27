package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.TreeMap;
import legacyconnector.v1_7_10.net.minecraft.world.GameRules;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A mod puts a value of its own into the map of 1.7.10's game rules. */
class OwnGameRule1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @SuppressWarnings("unchecked")
    private static TreeMap<String, Object> map(GameRules rules) throws ReflectiveOperationException {
        var field = GameRules.class.getDeclaredField("theGameRules");
        field.setAccessible(true);
        return (TreeMap<String, Object>) field.get(rules);
    }

    @Test
    void theModsValueDecides() throws ReflectiveOperationException {
        var rules = new GameRules();
        assertTrue(rules.getGameRuleBooleanValue("mobGriefing"));
        boolean[] near = {false};
        map(rules).put("mobGriefing", new GameRules.Value("true") {
            @Override
            public boolean getGameRuleBooleanValue() {
                return super.getGameRuleBooleanValue() && !near[0];
            }
        });
        assertTrue(rules.getGameRuleBooleanValue("mobGriefing"));
        near[0] = true;
        assertFalse(rules.getGameRuleBooleanValue("mobGriefing"));
        near[0] = false;
        rules.setOrCreateGameRule("mobGriefing", "false");
        assertFalse(rules.getGameRuleBooleanValue("mobGriefing"));
        assertEquals("false", rules.getGameRuleStringValue("mobGriefing"));
        rules.setOrCreateGameRule("mobGriefing", "true");
        assertTrue(rules.getGameRuleBooleanValue("mobGriefing"));
    }

    @Test
    void theOthersAreInTheMapToo() throws ReflectiveOperationException {
        var rules = new GameRules();
        rules.addGameRule("ownRule", "3");
        assertTrue(rules.hasRule("ownRule"));
        assertEquals("3", ((GameRules.Value) map(rules).get("ownRule")).getGameRuleStringValue());
        ((GameRules.Value) map(rules).get("ownRule")).setValue("4");
        assertEquals("4", rules.getGameRuleStringValue("ownRule"));
        assertTrue(map(rules).containsKey("keepInventory"));
    }
}
