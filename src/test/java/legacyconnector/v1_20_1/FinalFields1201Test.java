package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import org.junit.jupiter.api.Test;

/**
 * {@link FinalFields1201} through {@link Early1201}: Java 8's final-field hack (Pixelmon making {@code Lifecycle.EXPERIMENTAL} the stable lifecycle)
 * writes the static final; one the mod did not mark stays refused.
 */
class FinalFields1201Test {
    static final class Holder {
        static final Object VALUE = new Object();
        static final Object OTHER = new Object();
        static final Object KEPT = new Object();
        static final Object THROUGH_ACCESSOR = new Object();
    }

    @Test
    void theModifiersHackMakesAStaticFinalWritable() throws Exception {
        Field value = Early1201.classGetDeclaredField(Holder.class, "VALUE");
        Field other = Early1201.classGetDeclaredField(Holder.class, "OTHER");
        value.setAccessible(true);
        other.setAccessible(true);
        Field modifiers = Early1201.classGetDeclaredField(Field.class, "modifiers");
        modifiers.setAccessible(true);
        Early1201.fieldSetInt(modifiers, value, value.getModifiers() & ~Modifier.FINAL);
        assertEquals(value.getModifiers() & ~Modifier.FINAL, Early1201.fieldGetInt(modifiers, value));
        Object replacement = Early1201.fieldGet(other, null);
        Early1201.fieldSet(value, null, replacement);
        assertSame(Holder.OTHER, Early1201.fieldGet(value, null));
    }

    @Test
    void aStaticFinalTheModDidNotMarkStaysRefused() throws Exception {
        Field kept = Early1201.classGetDeclaredField(Holder.class, "KEPT");
        kept.setAccessible(true);
        assertThrows(IllegalAccessException.class, () -> Early1201.fieldSet(kept, null, new Object()));
        // the mark belongs to the Field object it was made on, as on Java 8
        Field modifiers = Early1201.classGetDeclaredField(Field.class, "modifiers");
        Early1201.fieldSetInt(modifiers, kept, kept.getModifiers() & ~Modifier.FINAL);
        Field again = Holder.class.getDeclaredField("KEPT");
        again.setAccessible(true);
        assertThrows(IllegalAccessException.class, () -> Early1201.fieldSet(again, null, new Object()));
    }

    /** The name answers with a class of the layer: it has to have every method the JDK kept, for the mods of newer versions that ask for those. */
    @Test
    void theFactoryHasWhatTheJdkKept() throws Exception {
        Class<?> factory = Early1201.classForName("sun.reflect.ReflectionFactory");
        for (var kept : sun.reflect.ReflectionFactory.class.getDeclaredMethods()) {
            if (!Modifier.isPublic(kept.getModifiers())) continue;
            var ours = factory.getMethod(kept.getName(), kept.getParameterTypes());
            if (kept.getReturnType() != sun.reflect.ReflectionFactory.class) assertEquals(kept.getReturnType(), ours.getReturnType(), kept.toString());
        }
    }

    /** The way of Forge's EnumHelper, which mods copied: everything looked up by name, the write through sun.reflect.FieldAccessor. */
    @Test
    void theAccessorOfJava8WritesAFieldThatIsNoLongerFinal() throws Exception {
        Class<?> factory = Early1201.classForName("sun.reflect.ReflectionFactory");
        Object made = Early1201.classGetDeclaredMethod(factory, "getReflectionFactory").invoke(null);
        var newAccessor = Early1201.classGetDeclaredMethod(factory, "newFieldAccessor", Field.class, boolean.class);
        var set = Early1201.classGetDeclaredMethod(Early1201.classForName("sun.reflect.FieldAccessor"), "set", Object.class, Object.class);
        Field field = Holder.class.getDeclaredField("THROUGH_ACCESSOR");
        field.setAccessible(true);
        Object value = new Object();
        Object refused = newAccessor.invoke(made, field, false);
        assertThrows(java.lang.reflect.InvocationTargetException.class, () -> set.invoke(refused, null, value));
        Field modifiers = Early1201.classGetDeclaredField(Field.class, "modifiers");
        Early1201.fieldSetInt(modifiers, field, field.getModifiers() & ~Modifier.FINAL);
        set.invoke(newAccessor.invoke(made, field, false), null, value);
        assertSame(value, field.get(null));
    }
}
