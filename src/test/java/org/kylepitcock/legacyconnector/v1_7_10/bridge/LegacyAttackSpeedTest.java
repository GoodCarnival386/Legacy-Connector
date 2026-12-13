package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

class LegacyAttackSpeedTest {
    /** combat.legacyAttacks gives no cooldown; items.modernCombat wins over it; both off is the bare hand. */
    @Test
    void optionsAndTheirPrecedence() {
        assertEquals(LegacyCombat1710.Mode.NO_COOLDOWN, LegacyCombat1710.mode(false, true));
        assertEquals(LegacyCombat1710.Mode.BARE_HAND, LegacyCombat1710.mode(false, false));
        assertEquals(LegacyCombat1710.Mode.MODERN_TABLE, LegacyCombat1710.mode(true, true));
        assertEquals(LegacyCombat1710.Mode.MODERN_TABLE, LegacyCombat1710.mode(true, false));
    }

    /** The recharge delay the game derives from the speed is under one tick, so the strength is always full. */
    @Test
    void noCooldownSpeedMeansNoRecharge() {
        double ticks = 1.0D / LegacyCombat1710.NO_COOLDOWN_SPEED * 20.0D;
        assertTrue(ticks < 1.0D);
    }

    @Test
    void recognisesTheAttackSpeedLine() {
        Component speed = Component.translatable("attribute.modifier.equals.0", "1,024", Component.translatable("attribute.name.generic.attack_speed"));
        Component damage = Component.translatable("attribute.modifier.equals.0", "8", Component.translatable("attribute.name.generic.attack_damage"));
        assertTrue(LegacyCombat1710.isAttackSpeedLine(speed));
        assertFalse(LegacyCombat1710.isAttackSpeedLine(damage));
        assertFalse(LegacyCombat1710.isAttackSpeedLine(Component.literal("Attack Speed")));
    }
}
