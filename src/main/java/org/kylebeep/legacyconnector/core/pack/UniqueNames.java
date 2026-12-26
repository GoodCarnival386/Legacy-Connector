package org.kylebeep.legacyconnector.core.pack;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Names for generated files: the first of a name keeps it, the next ones are {@code name_2}, {@code name_3}, ... The number to try next is remembered per
 * name, so a mod with a hundred thousand recipes for one item does not try every number for each.
 */
public final class UniqueNames {
    private final Set<String> used = new HashSet<>();
    private final Map<String, Integer> next = new HashMap<>();

    /** {@code name}, or the first free {@code name_<n>} within {@code scope}. */
    public String of(String scope, String name) {
        String prefix = scope + ":";
        int n = next.getOrDefault(prefix + name, 1);
        String out = n == 1 ? name : name + "_" + n;
        while (!used.add(prefix + out)) out = name + "_" + ++n;
        next.put(prefix + name, n + 1);
        return out;
    }
}
