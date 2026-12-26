package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.Comparator;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;

/**
 * Stand-in for 1.20.1's {@code net.minecraft.world.scores.Score} (a class holding one player's value for one objective). 1.21.1 hands out a
 * {@link ScoreAccess} instead; this wraps it and keeps the old method names ({@code mc-classes.tsv} renames {@code Score} to this class).
 */
public class LegacyScore {
    /** Lowest first, equal scores by owner name in reverse. */
    public static final Comparator<LegacyScore> SCORE_COMPARATOR = (a, b) -> a.getScore() != b.getScore() ? Integer.compare(a.getScore(), b.getScore())
            : b.getOwner().compareToIgnoreCase(a.getOwner());

    private final Scoreboard scoreboard;
    private final Objective objective;
    private final String owner;
    private final ScoreAccess access;

    /** 1.16 to 1.20's {@code new Score(scoreboard, objective, owner)}: the owner's score for the objective (created when missing, as 1.21.1 does). */
    public LegacyScore(Scoreboard scoreboard, Objective objective, String owner) {
        this.scoreboard = scoreboard;
        this.objective = objective;
        this.owner = owner;
        // true: the old setScore also set the scores the game keeps itself (health, level), only add refused them
        this.access = scoreboard.getOrCreatePlayerScore(ScoreHolder.forNameOnly(owner), objective, true);
    }

    /** {@code Score.isLocked()}: a trigger objective's score is locked until the player is allowed to trigger it again. */
    public boolean isLocked() {
        return access.locked();
    }

    /** {@code Score.setLocked(boolean)}. */
    public void setLocked(boolean locked) {
        if (locked) access.lock();
        else access.unlock();
    }

    public int getScore() {
        return access.get();
    }

    public void setScore(int value) {
        access.set(value);
    }

    public void add(int amount) {
        if (objective.getCriteria().isReadOnly()) throw new IllegalStateException("Cannot modify read-only score");
        access.add(amount);
    }

    public void increment() {
        add(1);
    }

    public void reset() {
        setScore(0);
    }

    public String getOwner() {
        return owner;
    }

    public Objective getObjective() {
        return objective;
    }

    public Scoreboard getScoreboard() {
        return scoreboard;
    }
}
