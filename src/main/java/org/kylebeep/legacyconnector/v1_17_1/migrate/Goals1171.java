package org.kylebeep.legacyconnector.v1_17_1.migrate;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.entity.ai.goal.DolphinJumpGoal;
import net.minecraft.world.entity.ai.goal.FollowFlockLeaderGoal;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LlamaFollowCaravanGoal;
import net.minecraft.world.entity.ai.goal.MoveToBlockGoal;
import net.minecraft.world.entity.ai.goal.RandomStrollGoal;
import net.minecraft.world.entity.ai.goal.StrollThroughVillageGoal;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;

/**
 * The goals of mods up to 1.17.1. There {@code Mob.serverAiStep} ran both goal selectors in full every tick: every goal was asked {@code canUse} or
 * {@code canContinueToUse} and every running one ticked. Since 1.18 a mob does that every other tick; between, only running goals that answer
 * {@code requiresUpdateEveryTick} are ticked, and the game's own goals halve their numbers ({@code reducedTickDelay}, {@code adjustedTickDelay}). A mod's goal
 * that counts ticks or draws a random number per tick took twice as long. The loader gives such goals {@code requiresUpdateEveryTick} (true) and marks those
 * with a {@code canUse} of their own ({@link EveryTick}); {@code GoalSelectorEveryTick1171Mixin} asks the marked ones in the ticks between as well.
 */
public final class Goals1171 {
    private Goals1171() {}

    /** A goal class of a mod up to 1.17.1 with its own {@code canUse}. */
    public interface EveryTick {}

    /** {@code requiresUpdateEveryTick()} of a mod's goal (mc-defaults.tsv). */
    public static boolean everyTick(Object goal) {
        return true;
    }

    /**
     * Whether the goal is asked in the ticks between too. Not one that extends a game goal whose own {@code canUse} or {@code canContinueToUse} counts in halves
     * (every caller of {@code Goal.reducedTickDelay} in 1.21.1 that a mod can extend): a mod's override mostly calls it, and asked every tick it would come twice
     * as often as in 1.17.1. Such a goal is ticked every tick and asked every other.
     */
    public static boolean askedEveryTick(Goal goal) {
        return goal instanceof EveryTick && !(goal instanceof TargetGoal || goal instanceof RandomStrollGoal || goal instanceof MoveToBlockGoal || goal instanceof TemptGoal
                || goal instanceof LeapAtTargetGoal || goal instanceof StrollThroughVillageGoal || goal instanceof DolphinJumpGoal
                || goal instanceof LlamaFollowCaravanGoal || goal instanceof FollowFlockLeaderGoal);
    }

    /**
     * {@code GoalSelector.tick} up to the ticking, for the marked goals alone and by the same steps: stop what may not go on, free its flags, start what may
     * run and takes its flags from goals that let it. A goal of the game that loses a flag to such a goal stops, as it did when all were asked together.
     */
    public static void askBetween(Set<WrappedGoal> goals, Map<Goal.Flag, WrappedGoal> locked, EnumSet<Goal.Flag> disabled, WrappedGoal none) {
        boolean any = false;
        for (WrappedGoal goal : goals) {
            if (!askedEveryTick(goal.getGoal())) continue;
            any = true;
            if (goal.isRunning() && (anyDisabled(goal, disabled) || !goal.canContinueToUse())) goal.stop();
        }
        if (!any) return;
        locked.entrySet().removeIf(e -> !e.getValue().isRunning());
        for (WrappedGoal goal : goals) {
            if (goal.isRunning() || !askedEveryTick(goal.getGoal()) || anyDisabled(goal, disabled) || !takesAllFlags(goal, locked, none) || !goal.canUse()) continue;
            for (Goal.Flag flag : goal.getFlags()) {
                locked.getOrDefault(flag, none).stop();
                locked.put(flag, goal);
            }
            goal.start();
        }
    }

    private static boolean anyDisabled(WrappedGoal goal, EnumSet<Goal.Flag> disabled) {
        for (Goal.Flag flag : goal.getFlags()) if (disabled.contains(flag)) return true;
        return false;
    }

    private static boolean takesAllFlags(WrappedGoal goal, Map<Goal.Flag, WrappedGoal> locked, WrappedGoal none) {
        for (Goal.Flag flag : goal.getFlags()) if (!locked.getOrDefault(flag, none).canBeReplacedBy(goal)) return false;
        return true;
    }
}
