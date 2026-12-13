package org.kylepitcock.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.network.chat.Component;
import org.junit.jupiter.api.Test;

class LegacyAttackSpeedTest {
    /** combat.legacyAttacks gives no cooldown; items.modernCombat wins over it; both off is the bare hand (NaN: no modifier). */
    @Test
    void optionsAndTheirPrecedence() {
        assertEquals(ItemBridge.NO_COOLDOWN_SPEED, ItemBridge.registeredAttackSpeed(null, false, true));
        assertTrue(Double.isNaN(ItemBridge.registeredAttackSpeed(null, false, false)));
        assertEquals(1.6D, ItemBridge.registeredAttackSpeed(null, true, true));
        assertEquals(1.6D, ItemBridge.registeredAttackSpeed(null, true, false));
    }

    /** The recharge delay the game derives from the speed is under one tick, so the strength is always full. */
    @Test
    void noCooldownSpeedMeansNoRecharge() {
        double ticks = 1.0D / ItemBridge.NO_COOLDOWN_SPEED * 20.0D;
        assertTrue(ticks < 1.0D);
    }

    @Test
    void recognisesTheAttackSpeedLine() {
        Component speed = Component.translatable("attribute.modifier.equals.0", "1,024", Component.translatable("attribute.name.generic.attack_speed"));
        Component damage = Component.translatable("attribute.modifier.equals.0", "8", Component.translatable("attribute.name.generic.attack_damage"));
        assertTrue(ItemBridge.isAttackSpeedLine(speed));
        assertFalse(ItemBridge.isAttackSpeedLine(damage));
        assertFalse(ItemBridge.isAttackSpeedLine(Component.literal("Attack Speed")));
    }
}
