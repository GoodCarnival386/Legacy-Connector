package org.kylebeep.legacyconnector.v1_7_10.client;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * What a drawing survey found. A finding a mod brings itself (an empty texture, a body part that needs its owner) is named beforehand as
 * {@code STATUS@ns:id}: it is listed as known and does not fail the survey, while any other finding of the same type still does.
 */
final class SurveyFindings {
    private final Set<String> known = new TreeSet<>();
    private final Set<String> seen = new TreeSet<>();
    private final List<String> found = new ArrayList<>();

    void known(Collection<String> entries) {
        for (String entry : entries) {
            if (!entry.matches("[A-Z-]+@[^@:]+:[^@:]+")) throw new IllegalArgumentException("survey: known=STATUS@ns:id, not " + entry);
            known.add(entry);
        }
    }

    /** Whether the finding is a new one (not known beforehand). */
    boolean add(Object id, String status, String detail) {
        String key = status + "@" + id;
        if (known.contains(key)) {
            seen.add(key);
            return false;
        }
        found.add(id + "(" + status + (detail.isEmpty() ? "" : " " + detail) + ")");
        return true;
    }

    boolean isEmpty() {
        return found.isEmpty();
    }

    int size() {
        return found.size();
    }

    /** The findings, then the known ones, then what was named as known and did not happen. */
    String text() {
        Set<String> not = new TreeSet<>(known);
        not.removeAll(seen);
        return (found.isEmpty() ? "" : ": " + String.join(" ", found)) + (seen.isEmpty() ? "" : "; known: " + String.join(" ", seen))
                + (not.isEmpty() ? "" : "; known but not seen: " + String.join(" ", not));
    }
}
