package org.kylebeep.legacyconnector.v1_6_4.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_6_4.net.minecraftforge.liquids.LiquidStack;
import legacyconnector.v1_6_4.net.minecraftforge.liquids.LiquidTank;
import org.junit.jupiter.api.Test;

/** A machine of 1.4.7 to 1.5.2 that empties its tank into a neighbour's "while something is taken": what is taken leaves the one and arrives in the other, so it ends. */
class LiquidPushLoopTest {
    @Test
    void aPushLoopEndsWhenTheNeighbourIsFull() {
        LiquidTank from = new LiquidTank(new LiquidStack(900, 4000, 3), 4000), to = new LiquidTank(2500);
        int rounds = 0;
        while (from.getLiquid() != null) {
            LiquidStack offer = from.getLiquid().copy();
            offer.amount = Math.min(offer.amount, 1000);
            int asked = to.fill(offer, false), taken = to.fill(offer, true);
            assertEquals(asked, taken, "asking and doing agree");
            if (taken <= 0) break;
            assertEquals(taken, from.drain(taken, true).amount);
            assertTrue(++rounds < 10, "the loop ends");
        }
        assertEquals(3, rounds);
        assertEquals(1500, from.getLiquid().amount);
        assertEquals(2500, to.getLiquid().amount);
        assertTrue(to.getLiquid().isLiquidEqual(from.getLiquid()));
    }

    @Test
    void anotherLiquidOrNoneIsRefused() {
        LiquidTank to = new LiquidTank(new LiquidStack(900, 10, 3), 1000);
        assertEquals(0, to.fill(new LiquidStack(900, 500, 4), true));
        assertEquals(0, to.fill(new LiquidStack(900, 0, 3), true));
        assertNull(to.drain(0, true));
        assertEquals(10, to.drain(5000, true).amount);
        assertNull(to.getLiquid());
        assertNull(to.drain(5, true));
    }
}
