package org.kylebeep.legacyconnector.v1_17_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;

/** The tick between two full goal passes, for goals of mods up to 1.17.1 ({@link Goals1171}). */
class Goals1171Test {
    private static class Plain extends Goal {
        boolean use = true, goOn = true;
        int asked, stopped;

        Plain(Flag... flags) {
            setFlags(flags.length == 0 ? EnumSet.noneOf(Flag.class) : EnumSet.copyOf(List.of(flags)));
        }

        @Override
        public boolean canUse() {
            asked++;
            return use;
        }

        @Override
        public boolean canContinueToUse() {
            return goOn;
        }

        @Override
        public void stop() {
            stopped++;
        }
    }

    private static final class Old extends Plain implements Goals1171.EveryTick {
        Old(Flag... flags) {
            super(flags);
        }
    }

    private static class Lure extends TemptGoal implements Goals1171.EveryTick {
        Lure() {
            super(null, 1.0D, s -> false, false);
        }
    }

    private final Map<Goal.Flag, WrappedGoal> locked = new java.util.EnumMap<>(Goal.Flag.class);
    private final EnumSet<Goal.Flag> disabled = EnumSet.noneOf(Goal.Flag.class);
    private final WrappedGoal none = new WrappedGoal(Integer.MAX_VALUE, new Plain()) {
        @Override
        public boolean isRunning() {
            return false;
        }
    };

    private List<WrappedGoal> ask(Goal... goals) {
        List<WrappedGoal> wrapped = new ArrayList<>();
        for (Goal g : goals) wrapped.add(new WrappedGoal(wrapped.size(), g));
        between(wrapped);
        return wrapped;
    }

    private void between(List<WrappedGoal> goals) {
        Set<WrappedGoal> set = new LinkedHashSet<>(goals);
        Goals1171.askBetween(set, locked, disabled, none);
    }

    @Test
    void anOldGoalIsAskedAndStarted() {
        Old old = new Old(Goal.Flag.MOVE);
        Plain plain = new Plain(Goal.Flag.LOOK);
        var goals = ask(old, plain);
        assertEquals(1, old.asked);
        assertTrue(goals.get(0).isRunning());
        assertEquals(goals.get(0), locked.get(Goal.Flag.MOVE));
        assertEquals(0, plain.asked, "the game's goals keep their tick");
        assertFalse(goals.get(1).isRunning());
        old.goOn = false;
        old.use = false;
        between(goals);
        assertEquals(1, old.stopped);
        assertTrue(locked.isEmpty());
    }

    @Test
    void theFlagsAreSharedAsInTheFullPass() {
        Old first = new Old(Goal.Flag.MOVE), second = new Old(Goal.Flag.MOVE);
        first.use = false;
        var goals = ask(first, second);
        assertTrue(goals.get(1).isRunning());
        first.use = true;
        between(goals);
        assertTrue(goals.get(0).isRunning(), "the smaller number takes the flag");
        assertEquals(1, second.stopped);
        disabled.add(Goal.Flag.MOVE);
        between(goals);
        assertEquals(1, first.stopped);
        assertFalse(goals.get(0).isRunning());
    }

    /** The game's own TemptGoal halves its waiting time for being asked every other tick: a mod's goal on top of it is asked no more often. */
    @Test
    void aGoalOnTopOfOneThatCountsInHalvesIsNotAskedMore() throws Exception {
        assertFalse(Goals1171.askedEveryTick(Allocated.of(Lure.class)));
        assertTrue(Goals1171.askedEveryTick(new Old()));
        assertFalse(Goals1171.askedEveryTick(new Plain()));
        assertTrue(Goals1171.everyTick(new Old()));
    }
}
