package org.kylepitcock.legacyconnector.v1_16_5.migrate;

/**
 * Methods 1.17 made every level view answer ({@code forward/1.16.5/mc-defaults.tsv}). A 1.16 mod's own view wraps a level of today, so it answers
 * today's overworld range: with 0 to 256 the blocks a wrapped level has below 0 would count as outside.
 */
public final class AbstractGaps1165 {
    private AbstractGaps1165() {}

    public static int height(Object view) {
        return 384;
    }

    public static int minBuildHeight(Object view) {
        return -64;
    }
}
