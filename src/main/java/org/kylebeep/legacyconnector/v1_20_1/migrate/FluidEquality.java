package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.invoke.TypeDescriptor;
import java.lang.runtime.ObjectMethods;
import java.util.Arrays;
import java.util.IdentityHashMap;
import java.util.Map;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Fluid stacks compared as Forge compared them. Forge's {@code FluidStack} (1.14.4 to 1.20.1) had a final {@code equals}: the same fluid with the same tag,
 * whatever the amount; NeoForge 1.21.1's has none, so two stacks are equal only when they are one object. A mod's filter then never matched, and a cache keyed
 * by a stack never found its entry and grew with every look (Thermal's tank quads, Mekanism's tank models). NeoForge's class stays as it is, because native
 * mods are written for it; the loader ({@code FluidEquality1201}) sends the comparisons of hosted mods here.
 * <p>
 * The hash is Forge 1.20.1's (fluid and tag). Up to 1.18.2 it also held the amount, against the contract with {@code equals}.
 */
public final class FluidEquality {
    private static final MethodHandle KEY;

    static {
        try {
            KEY = MethodHandles.lookup().findStatic(FluidEquality.class, "key", MethodType.methodType(Object.class, FluidStack.class));
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private FluidEquality() {}

    /** A fluid stack as a value, for the generated methods of a record. */
    private record Key(FluidStack stack) {
        @Override
        public boolean equals(Object o) {
            return o instanceof Key k && same(stack, k.stack);
        }

        @Override
        public int hashCode() {
            return FluidStack.hashFluidAndComponents(stack);
        }
    }

    private static Object key(FluidStack stack) {
        return stack == null ? null : new Key(stack);
    }

    private static boolean same(FluidStack a, FluidStack b) {
        return a == b || FluidStack.isSameFluidSameComponents(a, b);
    }

    /** {@code a.equals(b)}. */
    public static boolean equal(Object a, Object b) {
        return a instanceof FluidStack s ? b instanceof FluidStack t && same(s, t) : a.equals(b);
    }

    /** {@code a.hashCode()}. */
    public static int hash(Object a) {
        return a instanceof FluidStack s ? FluidStack.hashFluidAndComponents(s) : a.hashCode();
    }

    /** {@code Objects.equals(a, b)}. */
    public static boolean objectsEqual(Object a, Object b) {
        return a == b || a != null && equal(a, b);
    }

    /** {@code Objects.hashCode(a)}. */
    public static int objectsHash(Object a) {
        return a == null ? 0 : hash(a);
    }

    /** {@code Objects.hash(values)} and {@code Arrays.hashCode(values)}. */
    public static int hashAll(Object[] values) {
        if (values == null) return 0;
        int h = 1;
        for (Object v : values) h = 31 * h + objectsHash(v);
        return h;
    }

    /**
     * The key {@code map} already holds for {@code key}'s fluid and tag, else {@code key} itself: with it a lookup by identity finds what Forge's found, and
     * the first key put stays, as in any map. Looks through the keys, of which such a map has one per fluid. A map with a comparison of its own is left alone.
     */
    public static Object keyIn(Map<?, ?> map, Object key) {
        if (!(key instanceof FluidStack stack) || map.isEmpty() || OWN_COMPARISON.get(map.getClass()) || map.containsKey(key)) return key;
        // a baked model's own map (ModelCacheMaps) locks on itself for each call, not for a walk: another meshing thread may add a key meanwhile
        synchronized (map) {
            for (Object k : map.keySet()) if (k instanceof FluidStack s && same(s, stack)) return k;
        }
        return key;
    }

    private static final ClassValue<Boolean> OWN_COMPARISON = new ClassValue<>() {
        @Override
        protected Boolean computeValue(Class<?> type) {
            if (IdentityHashMap.class.isAssignableFrom(type) || java.util.SortedMap.class.isAssignableFrom(type)) return true;
            for (Class<?> c = type; c != null; c = c.getSuperclass()) if (c.getName().startsWith("it.unimi.dsi.fastutil.") && c.getName().contains("Custom")) return true;
            return false;
        }
    };

    /** {@link ObjectMethods#bootstrap} for {@code equals} and {@code hashCode} of a record with a fluid stack in it. */
    public static Object bootstrap(MethodHandles.Lookup lookup, String name, TypeDescriptor type, Class<?> record, String names, MethodHandle... getters)
            throws Throwable {
        MethodHandle[] values = Arrays.copyOf(getters, getters.length);
        for (int i = 0; i < values.length; i++) {
            if (values[i].type().returnType() == FluidStack.class) values[i] = MethodHandles.filterReturnValue(values[i], KEY);
        }
        return ObjectMethods.bootstrap(lookup, name, type, record, names, values);
    }
}
