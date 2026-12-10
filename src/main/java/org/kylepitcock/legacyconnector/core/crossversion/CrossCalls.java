package org.kylepitcock.legacyconnector.core.crossversion;

import java.lang.invoke.CallSite;
import java.lang.invoke.ConstantCallSite;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Links a call from one legacy version's mod into a class of another version's mod (the loader's {@code CrossVersionCalls} turns such calls into
 * {@code invokedynamic} with this bootstrap). The two sides name their game types after different shims (a 1.12.2 mod passes a
 * {@code legacyconnector.v1_12_2...ItemStack}, the 1.7.10 API takes a {@code legacyconnector.v1_7_10...ItemStack}), so the descriptor the caller
 * was compiled against does not exist in the target. The member is found by name, number of parameters and convertible types; each argument
 * and the result go through {@link CrossVersion#convert}. A call that finds no member throws {@link NoSuchMethodError} when it runs, as the
 * unbridged call would have, and is logged once.
 */
public final class CrossCalls {
    private static final Logger LOG = LoggerFactory.getLogger("Legacy Connector");

    public static final int STATIC = 0, VIRTUAL = 1, INTERFACE = 2, SPECIAL = 3, NEW = 4, GET_FIELD = 5, PUT_FIELD = 6, GET_STATIC = 7, PUT_STATIC = 8;

    /** Bootstrap descriptor the loader emits. */
    public static final String BOOTSTRAP_DESC =
            "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/String;Ljava/lang/String;I)Ljava/lang/invoke/CallSite;";

    private static final Set<String> REPORTED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private CrossCalls() {}

    /**
     * @param type   the caller's view: for instance members the receiver comes first; a constructor returns the new object
     * @param owner  internal name of the class the caller named
     * @param member member name ({@code <init>} for constructors)
     * @param kind   one of the constants above
     */
    public static CallSite link(MethodHandles.Lookup caller, String indyName, MethodType type, String owner, String member, int kind) throws Throwable {
        Class<?> ownerClass;
        try {
            ownerClass = Class.forName(owner.replace('/', '.'), false, caller.lookupClass().getClassLoader());
        } catch (ClassNotFoundException e) {
            return failing(type, new NoClassDefFoundError(owner), caller, owner, member);
        }
        try {
            MethodHandle target = switch (kind) {
                case GET_FIELD, PUT_FIELD, GET_STATIC, PUT_STATIC -> field(caller, ownerClass, member, type, kind);
                case NEW -> constructor(caller, ownerClass, type);
                default -> method(caller, ownerClass, member, type, kind);
            };
            if (target != null) return new ConstantCallSite(target.asType(type));
        } catch (ReflectiveOperationException | RuntimeException e) {
            return failing(type, new NoSuchMethodError(owner + "." + member + type + ": " + e), caller, owner, member);
        }
        return failing(type, new NoSuchMethodError("Legacy Connector: no member of " + owner + " named " + member + " fits the call " + type
                + " from " + caller.lookupClass().getName()), caller, owner, member);
    }

    /** Linked sites of {@link #invoke}, spread to take an argument array. */
    private static final java.util.Map<String, MethodHandle> SPREAD = new java.util.concurrent.ConcurrentHashMap<>();

    /**
     * The same link for classes too old for {@code invokedynamic} (class files before Java 7, most 1.7.10 mods): the loader replaces the call with a
     * generated static method of the caller that boxes the arguments into an array and calls this; the result is unboxed there.
     *
     * @param desc the call site's descriptor (receiver first for instance members)
     */
    public static Object invoke(Class<?> caller, String owner, String member, int kind, String desc, Object[] args) throws Throwable {
        String key = caller.getName() + ' ' + kind + ' ' + owner + '.' + member + desc;
        MethodHandle h = SPREAD.get(key);
        if (h == null) {
            MethodType type = MethodType.fromMethodDescriptorString(desc, caller.getClassLoader());
            MethodHandles.Lookup lookup;
            try {
                lookup = MethodHandles.privateLookupIn(caller, MethodHandles.lookup());
            } catch (IllegalAccessException e) {
                lookup = MethodHandles.lookup().in(caller);
            }
            h = link(lookup, "cross", type, owner, member, kind).getTarget()
                    .asSpreader(Object[].class, type.parameterCount())
                    .asType(MethodType.methodType(Object.class, Object[].class));
            SPREAD.put(key, h);
        }
        return h.invokeExact(args);
    }

    private static CallSite failing(MethodType type, Throwable error, MethodHandles.Lookup caller, String owner, String member) {
        if (REPORTED.add(caller.lookupClass().getName() + " " + owner + "." + member))
            LOG.warn("Legacy Connector: cross-version call from {} to {}.{} does not link: {}", caller.lookupClass().getName(), owner, member, error.getMessage());
        MethodHandle thrower = MethodHandles.throwException(type.returnType(), error.getClass()).bindTo(error);
        return new ConstantCallSite(MethodHandles.dropArguments(thrower, 0, type.parameterList()));
    }

    // ---- methods ----

    private static MethodHandle method(MethodHandles.Lookup caller, Class<?> owner, String name, MethodType type, int kind) throws ReflectiveOperationException {
        boolean isStatic = kind == STATIC;
        int skip = isStatic ? 0 : 1;
        List<Class<?>> callerParams = type.parameterList().subList(skip, type.parameterCount());
        Method best = null;
        int bestScore = -1;
        for (Method m : candidates(owner)) {
            if (!m.getName().equals(name) || Modifier.isStatic(m.getModifiers()) != isStatic || m.getParameterCount() != callerParams.size()) continue;
            int score = score(callerParams, m.getParameterTypes(), type.returnType(), m.getReturnType());
            if (score > bestScore) {
                best = m;
                bestScore = score;
            }
        }
        if (best == null) return null;
        MethodHandle h;
        if (kind == SPECIAL) {
            h = caller.findSpecial(best.getDeclaringClass(), best.getName(), MethodType.methodType(best.getReturnType(), best.getParameterTypes()), caller.lookupClass());
        } else {
            h = unreflect(caller, best);
        }
        return adapt(h, type, skip);
    }

    private static MethodHandle constructor(MethodHandles.Lookup caller, Class<?> owner, MethodType type) throws ReflectiveOperationException {
        Constructor<?> best = null;
        int bestScore = -1;
        for (Constructor<?> c : owner.getDeclaredConstructors()) {
            if (c.getParameterCount() != type.parameterCount()) continue;
            int score = score(type.parameterList(), c.getParameterTypes(), void.class, void.class);
            if (score > bestScore) {
                best = c;
                bestScore = score;
            }
        }
        if (best == null) return null;
        MethodHandle h;
        try {
            h = caller.unreflectConstructor(best);
        } catch (IllegalAccessException e) {
            best.setAccessible(true);
            h = MethodHandles.lookup().unreflectConstructor(best);
        }
        return adapt(h, type, 0);
    }

    private static MethodHandle field(MethodHandles.Lookup caller, Class<?> owner, String name, MethodType type, int kind) throws ReflectiveOperationException {
        Field f = findField(owner, name);
        if (f == null) return null;
        boolean get = kind == GET_FIELD || kind == GET_STATIC;
        MethodHandle h;
        try {
            h = get ? caller.unreflectGetter(f) : caller.unreflectSetter(f);
        } catch (IllegalAccessException e) {
            f.setAccessible(true);
            h = get ? MethodHandles.lookup().unreflectGetter(f) : MethodHandles.lookup().unreflectSetter(f);
        }
        int skip = kind == GET_FIELD || kind == PUT_FIELD ? 1 : 0;
        if (get && !CrossVersion.convertible(f.getType(), type.returnType())) return null;
        if (!get && !CrossVersion.convertible(type.parameterType(skip), f.getType())) return null;
        return adapt(h, type, skip);
    }

    private static Field findField(Class<?> owner, String name) {
        for (Class<?> c = owner; c != null; c = c.getSuperclass()) {
            for (Field f : c.getDeclaredFields()) if (f.getName().equals(name)) return f;
            for (Class<?> i : c.getInterfaces()) {
                Field f = findField(i, name);
                if (f != null) return f;
            }
        }
        return null;
    }

    /** Methods of the class and its ancestors, nearest first (public ones of interfaces included). */
    private static List<Method> candidates(Class<?> owner) {
        Set<Method> out = new LinkedHashSet<>();
        List<Class<?>> todo = new ArrayList<>();
        todo.add(owner);
        Set<Class<?>> seen = new java.util.HashSet<>();
        for (int i = 0; i < todo.size(); i++) {
            Class<?> c = todo.get(i);
            if (c == null || !seen.add(c)) continue;
            for (Method m : c.getDeclaredMethods()) if (!m.isSynthetic() || m.isBridge()) out.add(m);
            todo.add(c.getSuperclass());
            todo.addAll(List.of(c.getInterfaces()));
        }
        return new ArrayList<>(out);
    }

    private static MethodHandle unreflect(MethodHandles.Lookup caller, Method m) throws IllegalAccessException {
        try {
            return caller.unreflect(m);
        } catch (IllegalAccessException e) {
            m.setAccessible(true);
            return MethodHandles.lookup().unreflect(m);
        }
    }

    /** How well the target's types fit the caller's: -1 when a parameter or the result cannot be converted, higher for more exact matches. */
    private static int score(List<Class<?>> callerParams, Class<?>[] targetParams, Class<?> callerReturn, Class<?> targetReturn) {
        int score = 0;
        for (int i = 0; i < targetParams.length; i++) {
            Class<?> from = callerParams.get(i), to = targetParams[i];
            if (from == to) score += 3;
            else if (to.isAssignableFrom(from)) score += 2;
            else if (CrossVersion.convertible(from, to)) score += 1;
            else return -1;
        }
        if (callerReturn == void.class || callerReturn == targetReturn) return score + 1;
        if (callerReturn.isAssignableFrom(targetReturn)) return score;
        return CrossVersion.convertible(targetReturn, callerReturn) || targetReturn == Object.class ? score : -1;
    }

    /** Puts the conversions between the caller's types and the target's around {@code h}; the first {@code skip} parameters (receiver) are cast only. */
    private static MethodHandle adapt(MethodHandle h, MethodType callerType, int skip) {
        MethodType t = h.type();
        for (int i = skip; i < t.parameterCount(); i++) {
            MethodHandle filter = CrossVersion.converter(callerType.parameterType(i), t.parameterType(i));
            if (filter != null) h = MethodHandles.filterArguments(h, i, filter);
        }
        Class<?> want = callerType.returnType();
        Class<?> have = h.type().returnType();
        if (want == void.class) {
            if (have != void.class) h = h.asType(h.type().changeReturnType(void.class));
        } else if (have != void.class) {
            MethodHandle filter = CrossVersion.converter(have, want);
            if (filter != null) h = MethodHandles.filterReturnValue(h, filter);
        }
        return h;
    }
}
