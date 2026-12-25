package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.ArrayList;

/**
 * Which entities are being asked for their pose's eye height right now. Up to 1.20.1 a mod's {@code getEyeHeight(pose)} could read the entity's dimensions; since
 * 1.20.5 the dimensions hold the eye height, so they ask that method (loader {@code Mc1201Migration.askEyeHeight}) and must not ask it again from inside it.
 */
public final class EyeQuestions1201 {
    private static final ThreadLocal<ArrayList<Object>> ASKED = ThreadLocal.withInitial(ArrayList::new);

    private EyeQuestions1201() {}

    /** Whether {@code entity} may be asked: false while its own answer is being worked out on this thread. After true, {@link #end()} must follow. */
    public static boolean begin(Object entity) {
        ArrayList<Object> asked = ASKED.get();
        for (int i = 0; i < asked.size(); i++) if (asked.get(i) == entity) return false;
        asked.add(entity);
        return true;
    }

    /** The last entity asked has answered (or failed to). */
    public static void end() {
        ArrayList<Object> asked = ASKED.get();
        asked.remove(asked.size() - 1);
    }
}
