package org.kylebeep.legacyconnector.core.drive;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/**
 * What the driver uses and in which order. No game types. Fair shares: the next subject is always of the mod that has had the least so far. In a mod,
 * one subject of every class comes first (a second block of the same class runs nothing new), those with the most methods not tried first. The order
 * depends on nothing but the subjects, so two runs can be compared.
 */
public final class DrivePlan {
    /** The kinds, with what one of them costs, in ticks of one of the driver's places. */
    public enum Kind {
        BLOCK(120), ITEM(60), ENTITY(160), EFFECT(45), ENCHANTMENT(30), COMMAND(2), ADVANCEMENT(1);

        public final int cost;

        Kind(int cost) {
            this.cost = cost;
        }
    }

    /** One thing of a mod: {@code classKey} names its class, {@code untried} how many marked methods of that class have not run yet. */
    public record Subject(String mod, Kind kind, String id, String classKey, int untried) {}

    private static final Comparator<Subject> ORDER = Comparator.<Subject>comparingInt(s -> -s.untried()).thenComparing(Subject::kind)
            .thenComparing(Subject::id);

    private final Map<String, Deque<Subject>> queues = new TreeMap<>();
    private final Map<String, Long> spent = new TreeMap<>();
    private final Map<String, Integer> total = new TreeMap<>();

    public DrivePlan(List<Subject> subjects) {
        Map<String, List<Subject>> byMod = new TreeMap<>();
        for (Subject s : subjects) byMod.computeIfAbsent(s.mod(), k -> new ArrayList<>()).add(s);
        byMod.forEach((mod, list) -> {
            list.sort(ORDER);
            Set<String> seen = new HashSet<>();
            Deque<Subject> queue = new ArrayDeque<>();
            List<Subject> again = new ArrayList<>();
            for (Subject s : list) {
                if (seen.add(s.kind() + " " + s.classKey())) queue.add(s);
                else again.add(s);
            }
            queue.addAll(again);
            queues.put(mod, queue);
            spent.put(mod, 0L);
            total.put(mod, list.size());
        });
    }

    /** The next subject, or null when nothing is left. */
    public Subject next() {
        String best = null;
        for (var e : queues.entrySet()) {
            if (!e.getValue().isEmpty() && (best == null || spent.get(e.getKey()) < spent.get(best))) best = e.getKey();
        }
        if (best == null) return null;
        Subject s = queues.get(best).poll();
        spent.merge(best, (long) s.kind().cost, Long::sum);
        return s;
    }

    public int left() {
        return queues.values().stream().mapToInt(Deque::size).sum();
    }

    /** One line per mod with something not reached. */
    public List<String> notReached() {
        List<String> out = new ArrayList<>();
        queues.forEach((mod, queue) -> {
            if (queue.isEmpty()) return;
            Map<Kind, Integer> kinds = new java.util.EnumMap<>(Kind.class);
            for (Subject s : queue) kinds.merge(s.kind(), 1, Integer::sum);
            out.add(mod + ": " + queue.size() + " of " + total.get(mod) + " not reached " + kinds);
        });
        return out;
    }
}
