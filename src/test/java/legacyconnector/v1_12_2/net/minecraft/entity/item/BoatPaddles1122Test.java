package legacyconnector.v1_12_2.net.minecraft.entity.item;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The paddles of a mod's boat go round while it is rowed (they trembled in place, #233) and are heard once a round. */
class BoatPaddles1122Test {
    @Test
    void aRowingPaddleGoesRound() {
        float position = 0.0F;
        int heard = 0;
        for (int tick = 0; tick < 32; tick++) {
            if (EntityBoat.mcc$dips(position)) heard++;
            position = EntityBoat.mcc$turned(position, true);
        }
        assertEquals(4.0 * Math.PI, position, 1.0E-4);
        assertEquals(2, heard);
        assertEquals(0.0F, EntityBoat.mcc$turned(position, false));
    }
}
