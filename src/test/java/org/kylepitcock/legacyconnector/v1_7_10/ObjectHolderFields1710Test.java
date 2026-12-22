package org.kylepitcock.legacyconnector.v1_7_10;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** An {@code @ObjectHolder} on a class fills its public static finals and leaves the mod's other statics alone. */
class ObjectHolderFields1710Test {
    public static final Object HOLDER = null;
    public static Object own;
    static final Object HIDDEN = null;
    public final Object instance = null;

    @Test
    void onlyPublicStaticFinalsAreFilled() throws ReflectiveOperationException {
        assertTrue(fills("HOLDER"));
        assertFalse(fills("own"));
        assertFalse(fills("HIDDEN"));
        assertFalse(fills("instance"));
    }

    private static boolean fills(String name) throws ReflectiveOperationException {
        return Platform1710.classHolderFills(ObjectHolderFields1710Test.class.getDeclaredField(name));
    }
}
