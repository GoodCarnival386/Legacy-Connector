package org.kylepitcock.legacyconnector.core.crossversion;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Game objects of one legacy version handed to a mod of another version. Each shim family (1.7.10, which 1.2.5 to 1.6.4 forward to; 1.12.2;
 * Beta 1.7.3) registers its kinds of game object: the legacy class, how to reach the modern object behind it, and how to view a modern object
 * as one. Every conversion goes through the modern object, so a 1.12.2 stack reaches a 1.7.10 mod as the 1.7.10 view of the same modern stack,
 * a Beta world as the 1.12.2 view of the same level, and a modern type (a 1.20.1 mod's parameter) gets the modern object itself.
 * <p>
 * Used by {@link CrossCalls} (calls from one version's mod into another version's classes, linked by the loader's {@code CrossVersionCalls}),
 * by loader-generated bridge methods ({@link #convert}) and by the shared ore dictionary and inter-mod messages ({@link CrossOreDict},
 * {@link CrossImc}).
 */
public final class CrossVersion {
    private static final Logger LOG = LoggerFactory.getLogger("Legacy Connector");

    /** The families' registration classes; each has {@code public static void install()} and is skipped when its shim is not on the class path. */
    private static final String[] INSTALLERS = {
            "org.kylepitcock.legacyconnector.v1_7_10.bridge.CrossVersion1710",
            "org.kylepitcock.legacyconnector.v1_12_2.bridge.CrossVersion1122",
            "org.kylepitcock.legacyconnector.vb1_7_3.CrossVersionB173",
    };

    /**
     * One kind of game object of one family.
     *
     * @param family     the family id ("1.7.10", "1.12.2", "b1.7.3")
     * @param name       what it is ("itemstack", "item", "block", ...), for messages
     * @param type       the legacy class (subclasses count: a 1.7.10 EntityPlayer is an "entity")
     * @param modernType the modern class the conversions go through
     */
    public record Kind(String family, String name, Class<?> type, Class<?> modernType, Function<Object, Object> toModern, Function<Object, Object> fromModern) {}

    private static final List<Kind> KINDS = new CopyOnWriteArrayList<>();
    private static final Map<Class<?>, java.util.Optional<Kind>> BY_CLASS = new ConcurrentHashMap<>();
    private static final Map<Class<?>, java.util.Optional<Kind>> BY_TARGET = new ConcurrentHashMap<>();
    private static volatile boolean installed;

    private CrossVersion() {}

    /** The switch {@code legacyconnector.crossVersion} (on unless set to false). */
    public static boolean enabled() {
        return !"false".equalsIgnoreCase(org.kylepitcock.legacyconnector.core.flags.Flags.CROSS_VERSION.get());
    }

    /** Registers a kind (called by the family installers). */
    public static void register(String family, String name, Class<?> type, Class<?> modernType, Function<Object, Object> toModern, Function<Object, Object> fromModern) {
        KINDS.add(new Kind(family, name, type, modernType, toModern, fromModern));
        BY_CLASS.clear();
        BY_TARGET.clear();
    }

    /** Runs the families' installers once (each registers its kinds, ore dictionary and message queue). */
    public static void installAll() {
        if (installed) return;
        synchronized (CrossVersion.class) {
            if (installed) return;
            installed = true;
            for (String installer : INSTALLERS) {
                try {
                    Class.forName(installer, true, CrossVersion.class.getClassLoader()).getMethod("install").invoke(null);
                } catch (ClassNotFoundException | NoClassDefFoundError e) {
                    LOG.debug("Legacy Connector: cross-version kinds of {} not available", installer);
                } catch (Throwable t) {
                    LOG.warn("Legacy Connector: cross-version kinds of {} could not be registered", installer, t);
                }
            }
        }
    }

    /** The family of a shim class by its package ({@code legacyconnector.v1_6_4.} forwards to 1.7.10), or null for anything else. */
    public static String familyOf(Class<?> c) {
        while (c.isArray()) c = c.getComponentType();
        String n = c.getName();
        if (n.startsWith("legacyconnector.v1_7_10.") || n.startsWith("legacyconnector.v1_6_4.") || n.startsWith("legacyconnector_synth.v1_7_10.")
                || n.startsWith("legacyconnector_synth.v1_6_4.") || n.startsWith("legacyconnector_synth.v1_5_2.") || n.startsWith("legacyconnector_synth.v1_4_7.")) return "1.7.10";
        if (n.startsWith("legacyconnector.v1_12_2.") || n.startsWith("legacyconnector_synth.v1_12_2.")) return "1.12.2";
        if (n.startsWith("legacyconnector.vb1_7_3.") || n.startsWith("legacyconnector_synth.vb1_7_3.")) return "b1.7.3";
        return null;
    }

    /** The kind a value of class {@code c} is (the most specific registered type it extends), or null. */
    public static Kind kindOf(Class<?> c) {
        installAll();
        return BY_CLASS.computeIfAbsent(c, k -> {
            Kind best = null;
            for (Kind kind : KINDS) {
                if (!kind.type.isAssignableFrom(k)) continue;
                if (best == null || best.type.isAssignableFrom(kind.type)) best = kind;
            }
            return java.util.Optional.ofNullable(best);
        }).orElse(null);
    }

    /** The kind whose view a parameter of type {@code target} takes: target is the kind's type, a superclass of it, or (EntityPlayer) a subclass. */
    private static Kind kindForTarget(Class<?> target) {
        installAll();
        return BY_TARGET.computeIfAbsent(target, t -> {
            String family = familyOf(t);
            Kind best = null;
            for (Kind kind : KINDS) {
                if (family != null && !family.equals(kind.family)) continue;
                if (kind.type.isAssignableFrom(t)) {
                    // the nearest registered ancestor (EntityPlayer -> Entity)
                    if (best == null || best.type.isAssignableFrom(kind.type)) best = kind;
                } else if (t.isAssignableFrom(kind.type) && t != Object.class && family != null && best == null) {
                    best = kind; // a shim interface or superclass the kind implements
                }
            }
            return java.util.Optional.ofNullable(best);
        }).orElse(null);
    }

    /** True when a value of static type {@code from} can be handed to a parameter of type {@code to}, as it is or converted. */
    public static boolean convertible(Class<?> from, Class<?> to) {
        if (to.isAssignableFrom(from)) return true;
        if (from.isPrimitive() || to.isPrimitive()) return false;
        if (from.isArray() && to.isArray()) return convertible(from.getComponentType(), to.getComponentType());
        if (from.isArray() || to.isArray()) return false;
        Kind src = kindOf(from);
        Kind dst = kindForTarget(to);
        if (src == null && dst == null) return false;
        if (src != null && dst == null) return to.isAssignableFrom(src.modernType) || src.modernType.isAssignableFrom(to);
        if (src == null) return dst.modernType.isAssignableFrom(from) || from.isAssignableFrom(dst.modernType) || from == Object.class;
        return src.modernType.isAssignableFrom(dst.modernType) || dst.modernType.isAssignableFrom(src.modernType)
                || src.name.equals(dst.name) || compatibleNames(src.name, dst.name);
    }

    /** Kinds that go through related modern objects (a 1.12.2 block state to a 1.7.10 block). */
    private static boolean compatibleNames(String a, String b) {
        return (a.equals("blockstate") && b.equals("block")) || (a.equals("block") && b.equals("blockstate"));
    }

    /**
     * {@code value} as a {@code target}: unchanged when it already is one, else through the modern object. Arrays are converted element by element.
     *
     * @throws ClassCastException when there is no conversion
     */
    public static Object convert(Object value, Class<?> target) {
        if (value == null || target.isInstance(value)) return value;
        if (target.isArray() && value.getClass().isArray()) {
            int n = java.lang.reflect.Array.getLength(value);
            Object out = java.lang.reflect.Array.newInstance(target.getComponentType(), n);
            for (int i = 0; i < n; i++) java.lang.reflect.Array.set(out, i, convert(java.lang.reflect.Array.get(value, i), target.getComponentType()));
            return out;
        }
        Kind src = kindOf(value.getClass());
        Object modern = src == null ? value : src.toModern.apply(value);
        if (modern == null) return null;
        if (target.isInstance(modern)) return modern;
        Kind dst = kindForTarget(target);
        if (dst == null) throw new ClassCastException("Legacy Connector: no cross-version conversion of " + value.getClass().getName() + " to " + target.getName());
        Object out = dst.fromModern.apply(modern);
        if (out == null || target.isInstance(out)) return out;
        throw new ClassCastException("Legacy Connector: " + value.getClass().getName() + " converted to " + out.getClass().getName() + ", not the "
                + target.getName() + " the other version's code takes");
    }

    private static final MethodHandle CONVERT;
    static {
        try {
            CONVERT = MethodHandles.lookup().findStatic(CrossVersion.class, "convert", MethodType.methodType(Object.class, Object.class, Class.class));
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    /** A filter {@code (from) -> to} converting one value, or null when {@code from} is already a {@code to}. */
    public static MethodHandle converter(Class<?> from, Class<?> to) {
        if (to.isAssignableFrom(from)) return null;
        if (from.isPrimitive() || to.isPrimitive()) return null; // asType boxes and unboxes
        return MethodHandles.insertArguments(CONVERT, 1, to).asType(MethodType.methodType(to, from));
    }
}
