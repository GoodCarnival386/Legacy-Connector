package org.kylebeep.legacyconnector.v1_13_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.EnumSet;
import net.minecraft.world.entity.ai.goal.Goal;
import org.junit.jupiter.api.Test;

/** The bits of a 1.13.2 task as 1.14's flags: the swim task had 4, the idle look 3, eating grass 7 (read from both games' own tasks). */
class Goals1132Test {
    private static Goal task(int bits) {
        Goal g = new Goal() {
            @Override
            public boolean canUse() {
                return false;
            }
        };
        Goals1132.setMutexBits(g, bits);
        return g;
    }

    @Test
    void bitsAreFlags() {
        assertEquals(EnumSet.of(Goal.Flag.JUMP), task(4).getFlags());
        assertEquals(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK), task(3).getFlags());
        assertEquals(EnumSet.of(Goal.Flag.MOVE, Goal.Flag.LOOK, Goal.Flag.JUMP), task(7).getFlags());
        assertEquals(EnumSet.noneOf(Goal.Flag.class), task(8).getFlags());
        for (int bits = 0; bits < 8; bits++) assertEquals(bits, Goals1132.getMutexBits(task(bits)));
    }
}
