package org.kylepitcock.legacyconnector.v1_12_2;

import java.lang.reflect.Field;

/**
 * Why a 1.12.2 object holder found its name but stays unset (as Forge 1.12 left it): the registered object is not of the field's type. Other
 * class names tell another object under the name (an earlier registration kept); equal names with different loaders tell the field's class and
 * the object's class are two copies of one class.
 */
public final class HolderMismatch1122 {
    private HolderMismatch1122() {}

    public static String describe(Field f, String name, Object value) {
        Class<?> want = f.getType(), got = value.getClass();
        String why = want.getName().equals(got.getName())
                ? "the same class from two class loaders (" + got.getClassLoader() + " vs " + want.getClassLoader() + ")"
                : "another object under the name";
        return "Object holder " + f.getDeclaringClass().getName() + "." + f.getName() + " (" + name + ") stays unset: the registry holds a "
                + got.getName() + " there, the field wants a " + want.getName() + "; " + why;
    }
}
