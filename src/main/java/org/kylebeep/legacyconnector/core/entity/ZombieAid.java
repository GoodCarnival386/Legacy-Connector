package org.kylebeep.legacyconnector.core.entity;

/** What a legacy mod answered when one of the game's zombies would call for help; no answer leaves it to the game's chance. */
public final class ZombieAid {
    public enum Answer {
        /** The game's reinforcement code does not run. */
        DENY,
        /** A zombie comes without the difficulty, chance and game rule checks. */
        ALLOW
    }

    private ZombieAid() {}

    public static Answer combine(Answer first, Answer second) {
        if (first == Answer.DENY || second == Answer.DENY) return Answer.DENY;
        return first != null ? first : second;
    }
}
