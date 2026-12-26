package org.kylebeep.legacyconnector.core;

import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryType;
import java.util.ArrayDeque;
import java.util.Locale;
import java.util.Set;

/**
 * Whether the game has enough memory. With too little of it Java stops the whole game for a second or more to clear the heap (a full collection)
 * and soon has to again: the server falls behind and the picture stands still although no tick and no frame costs much. The reports say so
 * ({@link ServerLagLog}, {@code logs/legacyconnector-degraded.txt}), because nothing in their list of busy methods would. Collectors that work beside the
 * game (ZGC, Shenandoah) do no full collections: there it is a heap that stays nearly full after them, when they run without end and threads wait for memory.
 */
public final class HeapWatch {
    /** Collectors that stop the game and clear the whole heap. The others run beside it or take milliseconds. */
    private static final Set<String> FULL = Set.of("G1 Old Generation", "PS MarkSweep", "MarkSweepCompact");
    /** Percent of the time spent in full collections from which the memory is called too little. */
    static final int TOO_MUCH = 5;
    /** The share is looked at over this long, so that a quiet hour before does not hide it. */
    private static final long WINDOW_MS = 120_000;
    /** One long collection while a world loads is no lack of memory. */
    private static final int MIN_FULL = 3;
    /** Percent of the heap left in use by a collection from which the game has no room to work in, when it stays so for {@link #STAYS_MS}. */
    static final int NO_ROOM = 90;
    private static final long STAYS_MS = 60_000;
    /** The log has the line again after this long. */
    private static final long AGAIN_MS = 15 * 60_000;

    private static final HeapWatch GAME = new HeapWatch();

    /** The heap and the full collections since the game started; {@code liveMb}: what the last collection left in the old generation, -1 before the first. */
    record Reading(long atMs, long maxMb, long usedMb, long liveMb, long full, long fullMs) {}

    private final ArrayDeque<Reading> window = new ArrayDeque<>();
    private Reading told;
    private long worstPercent;
    private long warnedAt = Long.MIN_VALUE;
    /** Since when the heap is nearly full after collections; -1 when it is not. */
    private long fullSince = -1;

    HeapWatch() {}

    static Reading read() {
        Runtime rt = Runtime.getRuntime();
        long full = 0, fullMs = 0, live = -1;
        for (GarbageCollectorMXBean b : ManagementFactory.getGarbageCollectorMXBeans()) {
            if (!FULL.contains(b.getName())) continue;
            full += Math.max(0, b.getCollectionCount());
            fullMs += Math.max(0, b.getCollectionTime());
        }
        for (var pool : ManagementFactory.getMemoryPoolMXBeans()) {
            if (pool.getType() != MemoryType.HEAP || !keepsData(pool.getName())) continue;
            var after = pool.getCollectionUsage();
            if (after != null && after.getUsed() > 0) live = after.getUsed() >> 20;
        }
        return new Reading(System.nanoTime() / 1_000_000, rt.maxMemory() >> 20, (rt.totalMemory() - rt.freeMemory()) >> 20, live, full, fullMs);
    }

    /** Whether a heap pool holds what outlived collections: the old one, or the only one of a collector without ages ("ZHeap", "Shenandoah"). */
    static boolean keepsData(String pool) {
        return !pool.contains("Eden") && !pool.contains("Survivor") && !pool.contains("Young");
    }

    /** Looks at the game's memory (every second or so). The line for the log when it became too little, else null. */
    public static String look() {
        return GAME.add(read());
    }

    /** The game's memory for a report: maximum, share in use, full collections since the last report. */
    public static String forReport() {
        return GAME.text(read(), true);
    }

    /** The same for a file that is written again and again: over the whole game. */
    public static String forFile() {
        return GAME.text(read(), false);
    }

    /**
     * How much of the heap the last collections left in use, in percent: what the game holds, without the garbage of the moment. For work that can wait until
     * there is memory. Unlike the full collections it also tells with collectors that never stop the game for one (ZGC, Shenandoah).
     */
    public static int livePercent() {
        long live = 0;
        for (var pool : ManagementFactory.getMemoryPoolMXBeans()) {
            if (pool.getType() != MemoryType.HEAP || !keepsData(pool.getName())) continue;
            var after = pool.getCollectionUsage();
            var now = pool.getUsage();
            if (now != null) live += live(after == null ? 0 : after.getUsed(), now.getUsed());
        }
        return (int) (live * 100 / Math.max(1, Runtime.getRuntime().maxMemory()));
    }

    /** Of a pool of old data: what its last collection left, or less when something of it is gone since; before the first one all of it. */
    static long live(long afterCollection, long now) {
        return afterCollection > 0 ? Math.min(afterCollection, now) : now;
    }

    synchronized String add(Reading now) {
        if (told == null) told = now;
        window.addLast(now);
        // the first one is the newest that is old enough
        while (window.size() > 2 && now.atMs - second().atMs >= WINDOW_MS) window.removeFirst();
        long percent = recentPercent(now);
        worstPercent = Math.max(worstPercent, percent);
        if (heldPercent(now) < NO_ROOM) fullSince = -1;
        else if (fullSince < 0) fullSince = now.atMs;
        boolean noRoom = noRoom(now);
        if (percent <= TOO_MUCH && !noRoom || warnedAt != Long.MIN_VALUE && now.atMs - warnedAt < AGAIN_MS) return null;
        warnedAt = now.atMs;
        return percent > TOO_MUCH ? tooLittle(percent, now) : noRoomLeft(now);
    }

    private static long heldPercent(Reading now) {
        return now.liveMb < 0 ? 0 : live(now.liveMb, now.usedMb) * 100 / Math.max(1, now.maxMb);
    }

    private boolean noRoom(Reading now) {
        return fullSince >= 0 && now.atMs - fullSince >= STAYS_MS && heldPercent(now) >= NO_ROOM;
    }

    private Reading second() {
        var it = window.iterator();
        it.next();
        return it.next();
    }

    private long recentPercent(Reading now) {
        if (window.isEmpty()) return 0;
        Reading from = window.getFirst();
        return now.full - from.full < MIN_FULL ? 0 : percent(from, now, WINDOW_MS / 2);
    }

    private static long percent(Reading from, Reading to, long atLeastMs) {
        return (to.fullMs - from.fullMs) * 100 / Math.max(Math.max(1, atLeastMs), to.atMs - from.atMs);
    }

    synchronized String text(Reading now, boolean sinceLast) {
        Reading from = sinceLast && told != null ? told : null;
        long full = now.full - (from == null ? 0 : from.full), ms = now.fullMs - (from == null ? 0 : from.fullMs);
        StringBuilder out = new StringBuilder(String.format(Locale.ROOT, "Memory: at most %d MB for the game, %d MB in use (%d%%)", now.maxMb, now.usedMb,
                now.usedMb * 100 / Math.max(1, now.maxMb)));
        if (now.liveMb >= 0) out.append(", ").append(now.liveMb).append(" MB of it left by the last collection of old data");
        out.append("; full collections ").append(from == null ? "so far " : "since the last report ").append(full).append(", ").append(ms).append(" ms");
        if (full > 0) out.append(" (").append(ms / full).append(" ms each, the whole game stands still)");
        out.append('.');
        long percent = recentPercent(now);
        if (sinceLast) {
            if (from != null && full >= MIN_FULL) percent = Math.max(percent, percent(from, now, WINDOW_MS / 2));
            told = now;
        } else percent = Math.max(percent, worstPercent);
        if (percent > TOO_MUCH) out.append(' ').append(tooLittle(percent, now));
        else if (noRoom(now)) out.append(' ').append(noRoomLeft(now));
        return out.toString();
    }

    private static String noRoomLeft(Reading now) {
        return "The game has too little memory: " + live(now.liveMb, now.usedMb) + " of its " + now.maxMb
                + " MB stay in use, so Java clears the heap without end and everything waits for it. Give it more in the launcher (-Xmx), as long as the computer has that much free.";
    }

    private static String tooLittle(long percent, Reading now) {
        return "The game has too little memory: it stood still for " + percent + "% of the time to clear its " + now.maxMb
                + " MB. Give it more in the launcher (-Xmx), as long as the computer has that much free.";
    }
}
