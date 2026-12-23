package org.kylepitcock.legacyconnector.loader.transform;

import java.lang.ref.WeakReference;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import org.kylepitcock.legacyconnector.loader.shim.ClassInfo;

/**
 * What the mixins of the other jars of a set add to a class, asked per target. A peer map that implements this can record the question; walking all peer
 * classes for it made every cached translation depend on the whole set.
 */
public interface PeerMixins {
    /** The mixin classes of the other jars that target the class, each with the methods it adds ({@code name + descriptor}); classes that add none are left out. */
    Map<String, Set<String>> mixinsOn(String target);

    /** The view of a peer map: its own when it has one, else an index over its classes (kept for the last map: one set is asked by all its jars). */
    static PeerMixins of(Map<String, ClassInfo> peers) {
        if (peers instanceof PeerMixins own) return own;
        Index last = Index.last;
        if (last == null || last.of.get() != peers) Index.last = last = new Index(peers);
        return last;
    }

    /** By target class. The map must not change after the first question. */
    final class Index implements PeerMixins {
        private static volatile Index last;
        private final WeakReference<Map<String, ClassInfo>> of;
        private final Map<String, Map<String, Set<String>>> byTarget = new HashMap<>();

        private Index(Map<String, ClassInfo> peers) {
            of = new WeakReference<>(peers);
            for (ClassInfo c : peers.values()) {
                if (c.mixinMethods.isEmpty()) continue;
                for (String t : c.mixinTargets) byTarget.computeIfAbsent(t, k -> new HashMap<>()).put(c.name, c.mixinMethods);
            }
        }

        @Override
        public Map<String, Set<String>> mixinsOn(String target) {
            return byTarget.getOrDefault(target, Map.of());
        }
    }
}
