package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.client.gui.achievement.GuiAchievement;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.stats.Achievement;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** What a mod shows in 1.7.10's achievement window: an achievement with its name, or a hint in its own words until the mod takes it away. */
class AchievementWindow1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static Achievement hint() {
        return new Achievement("test.hint", "testHint", 0, 0, (ItemStack) null, null);
    }

    @Test
    void aHintShowsItsDescriptionUntilItIsTakenAway() {
        var window = new GuiAchievement(null);
        var hint = hint();
        window.func_146255_b(hint);
        assertTrue(window.mcc$open());
        assertEquals(List.of(hint.getDescription()), window.mcc$lines());
        window.clearAchievements();
        assertFalse(window.mcc$open());
    }

    @Test
    void anAnnouncedAchievementShowsItsName() {
        var window = new GuiAchievement(null);
        var hint = hint();
        window.func_146256_a(hint);
        assertEquals(2, window.mcc$lines().size());
        assertEquals(hint.getStatName().getUnformattedText(), window.mcc$lines().get(1));
    }
}
