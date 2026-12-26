package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.util.MovementInput;
import net.minecraft.client.player.Input;
import org.junit.jupiter.api.Test;

/** A mod's player class with an onLivingUpdate of its own asks the movement input to read the keys: nothing else does then (#336). */
class MovementKeys1122Test {
    private static final class Keys extends Input {
        boolean shift;

        @Override
        public void tick(boolean slow, float by) {
            forwardImpulse = 1;
            leftImpulse = -1;
            jumping = true;
            shiftKeyDown = shift;
        }
    }

    @Test
    void theKeysAreReadWhenAsked() {
        Keys keys = new Keys();
        MovementInput input = MovementInput.mcc$of(keys);
        input.updatePlayerMoveState();
        assertEquals(1.0F, MovementInput.mcc$get$moveForward(input));
        assertTrue(MovementInput.mcc$get$jump(input));
        keys.shift = true;
        input.updatePlayerMoveState();
        assertEquals(0.3F, MovementInput.mcc$get$moveForward(input));
        assertEquals(-0.3F, MovementInput.mcc$get$moveStrafe(input));
    }

    @Test
    void aModsOwnInputKeepsItsValues() {
        MovementInput own = new MovementInput();
        MovementInput.mcc$set$moveForward(own, 0.5F);
        own.updatePlayerMoveState();
        assertEquals(0.5F, MovementInput.mcc$get$moveForward(own));
    }
}
