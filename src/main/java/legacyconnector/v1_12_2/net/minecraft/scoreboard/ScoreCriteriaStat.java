package legacyconnector.v1_12_2.net.minecraft.scoreboard;

import legacyconnector.v1_12_2.net.minecraft.stats.StatBase;

/** A statistic as what an objective counts, under the statistic's id. Every modern statistic is a criterion itself, so the game does the counting. */
public class ScoreCriteriaStat extends ScoreCriteria {
    private final StatBase stat;

    public ScoreCriteriaStat(StatBase statIn) {
        super(statIn.statId);
        this.stat = statIn;
    }

    /** The modern statistic, or a criterion only commands and code change, for a statistic of a mod's own. */
    @Override
    public net.minecraft.world.scores.criteria.ObjectiveCriteria mcc$modern() {
        var modern = this.stat.mcc$modern();
        return modern != null ? modern : net.minecraft.world.scores.criteria.ObjectiveCriteria.DUMMY;
    }
}
