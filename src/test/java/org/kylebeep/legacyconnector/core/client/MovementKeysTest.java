package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.client.player.Input;
import org.junit.jupiter.api.Test;

/** A mod's player class with an onLivingUpdate of its own asks the movement input to read the keys: nothing else does then (#666). */
class MovementKeysTest {
    private static final class Keys extends Input {
        boolean forward = true, space = true, shift;

        @Override
        public void tick(boolean slow, float by) {
            forwardImpulse = forward ? 1 : 0;
            leftImpulse = -1;
            jumping = space;
            shiftKeyDown = shift;
        }
    }

    @Test
    void of1710() {
        Keys keys = new Keys();
        var input = new legacyconnector.v1_7_10.net.minecraft.util.MovementInput();
        input.mcc$read(keys);
        assertEquals(1, input.moveForward);
        assertEquals(-1, input.moveStrafe);
        assertTrue(input.jump);
        keys.shift = true;
        input.mcc$read(keys);
        assertEquals(0.3F, input.moveForward);
        assertTrue(input.sneak);
    }
}
