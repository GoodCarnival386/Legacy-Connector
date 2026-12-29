package org.kylebeep.legacyconnector.core;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * How many lines of one kind a console shows: a mod's error that comes back with every hit, tick or chunk fills it otherwise. Of one kind are the
 * lines of one logger with the same text before its values are filled in. The log file is not limited.
 */
final class RepeatedLines {
    static final int A_MINUTE = 20;
    private static final long MINUTE = 60_000L;
    private static final int KINDS = 2048;

    enum Answer { SHOW, SHOW_LAST, HIDE }

    private static final class Count {
        long since;
        int lines;
    }

    private final ConcurrentHashMap<String, Count> kinds = new ConcurrentHashMap<>();
    private final Set<String> told;

    /** @param told the kinds somebody was told about, shared by the consoles of one log: a notice goes to all of them */
    RepeatedLines(Set<String> told) {
        this.told = told;
    }

    static Set<String> nobodyTold() {
        return ConcurrentHashMap.newKeySet();
    }

    /** {@code SHOW_LAST}, once for a kind: this is the last line shown this minute and nobody was told so yet. */
    Answer ask(String logger, String format, long now) {
        String kind = logger + '|' + format;
        Count count = kinds.get(kind);
        if (count == null) {
            // texts put together by hand are a kind each: forget them before they fill the memory
            if (kinds.size() >= KINDS) {
                kinds.clear();
                told.clear();
            }
            count = kinds.computeIfAbsent(kind, k -> new Count());
        }
        synchronized (count) {
            if (count.lines == 0 || now - count.since >= MINUTE) {
                count.since = now;
                count.lines = 0;
            }
            if (++count.lines < A_MINUTE) return Answer.SHOW;
            if (count.lines > A_MINUTE) return Answer.HIDE;
            return told.add(kind) ? Answer.SHOW_LAST : Answer.SHOW;
        }
    }
}
