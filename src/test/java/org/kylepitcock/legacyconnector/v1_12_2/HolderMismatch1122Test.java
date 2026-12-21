package org.kylepitcock.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.net.URL;
import java.net.URLClassLoader;
import org.junit.jupiter.api.Test;

/**
 * A 1.12.2 object holder whose name is registered with an object of another type stays unset (as in Forge 1.12); the warning names which case it
 * is: another object under the name, or one class loaded twice (the field's class and the object's class from two loaders).
 */
class HolderMismatch1122Test {
    public static class Holders {
        public static Holders INHIBITOR;
    }

    @Test
    void anotherObjectUnderTheNameIsNamed() throws Exception {
        Field f = Holders.class.getField("INHIBITOR");
        String msg = HolderMismatch1122.describe(f, "incorporeal:corporea_inhibitor", "a block registered first");
        assertTrue(msg.contains("incorporeal:corporea_inhibitor"), msg);
        assertTrue(msg.contains("the registry holds a java.lang.String"), msg);
        assertTrue(msg.contains("another object under the name"), msg);
    }

    @Test
    void oneClassFromTwoLoadersIsNamed() throws Exception {
        Field f = Holders.class.getField("INHIBITOR");
        URL here = Holders.class.getProtectionDomain().getCodeSource().getLocation();
        try (URLClassLoader other = new URLClassLoader(new URL[] {here}, null)) {
            Object twin = other.loadClass(Holders.class.getName()).getDeclaredConstructor().newInstance();
            String msg = HolderMismatch1122.describe(f, "incorporeal:corporea_inhibitor", twin);
            assertTrue(msg.contains("the same class from two class loaders"), msg);
        }
    }
}
