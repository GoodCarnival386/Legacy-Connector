package legacyconnector.v1_20_1;

import java.lang.invoke.MethodHandle;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/**
 * Java 8's {@code sun.reflect} classes for mods of 1.13 to 1.16 that look them up by name to write a final field or to make an enum constant, as Forge's own
 * {@code EnumHelper} did: {@code ReflectionFactory.newFieldAccessor(field, false).set(target, value)}. The JDK kept {@code sun.reflect.ReflectionFactory}
 * without these methods, so the lookup of the method failed and the field kept its old value. Mods of 1.17 to 1.20.1 get the same class for the name, so it
 * has the methods the JDK kept as well. Names no game class ({@link Early1201} answers with it).
 */
public final class OldReflection1201 {
    private OldReflection1201() {}

    /** The class that stands in for one of these names, or null. */
    static Class<?> named(String name) {
        return switch (name) {
            case "sun.reflect.ReflectionFactory" -> ReflectionFactory.class;
            case "sun.reflect.FieldAccessor" -> FieldAccessor.class;
            case "sun.reflect.ConstructorAccessor" -> org.kylebeep.legacyconnector.compat.jdk.ConstructorAccessor.class;
            case null, default -> null;
        };
    }

    public static final class ReflectionFactory {
        private static final ReflectionFactory INSTANCE = new ReflectionFactory();
        private static final sun.reflect.ReflectionFactory JDK = sun.reflect.ReflectionFactory.getReflectionFactory();

        private ReflectionFactory() {}

        public static ReflectionFactory getReflectionFactory() {
            return INSTANCE;
        }

        /** As in Java 8, the accessor of a field that is final now refuses writes; {@code override} lifts that for an instance field only. */
        public FieldAccessor newFieldAccessor(Field field, boolean override) {
            boolean isFinal = Modifier.isFinal(FinalFields1201.getModifiers(field));
            return new FieldAccessor(field, !isFinal || override && !Modifier.isStatic(field.getModifiers()));
        }

        public org.kylebeep.legacyconnector.compat.jdk.ConstructorAccessor newConstructorAccessor(Constructor<?> constructor) {
            return org.kylebeep.legacyconnector.compat.jdk.ReflectionFactory.getReflectionFactory().newConstructorAccessor(constructor);
        }

        public Constructor<?> newConstructorForSerialization(Class<?> type, Constructor<?> constructor) {
            return JDK.newConstructorForSerialization(type, constructor);
        }

        public Constructor<?> newConstructorForSerialization(Class<?> type) {
            return JDK.newConstructorForSerialization(type);
        }

        public Constructor<?> newConstructorForExternalization(Class<?> type) {
            return JDK.newConstructorForExternalization(type);
        }

        public MethodHandle readObjectForSerialization(Class<?> type) {
            return JDK.readObjectForSerialization(type);
        }

        public MethodHandle readObjectNoDataForSerialization(Class<?> type) {
            return JDK.readObjectNoDataForSerialization(type);
        }

        public MethodHandle writeObjectForSerialization(Class<?> type) {
            return JDK.writeObjectForSerialization(type);
        }

        public MethodHandle readResolveForSerialization(Class<?> type) {
            return JDK.readResolveForSerialization(type);
        }

        public MethodHandle writeReplaceForSerialization(Class<?> type) {
            return JDK.writeReplaceForSerialization(type);
        }

        public boolean hasStaticInitializerForSerialization(Class<?> type) {
            return JDK.hasStaticInitializerForSerialization(type);
        }

        public java.io.OptionalDataException newOptionalDataExceptionForSerialization(boolean endOfData) {
            return JDK.newOptionalDataExceptionForSerialization(endOfData);
        }
    }

    /** What {@code newFieldAccessor} answers. */
    public static final class FieldAccessor {
        private final Field field;
        private final boolean writable;

        private FieldAccessor(Field field, boolean writable) {
            this.field = field;
            this.writable = writable;
        }

        public Object get(Object target) throws IllegalAccessException {
            field.setAccessible(true);
            return field.get(target);
        }

        public void set(Object target, Object value) throws IllegalAccessException {
            if (!writable) throw new IllegalAccessException("Can not set final field " + field);
            if (FinalFields1201.put(field, target, value)) return;
            field.setAccessible(true);
            field.set(target, value);
        }
    }
}
