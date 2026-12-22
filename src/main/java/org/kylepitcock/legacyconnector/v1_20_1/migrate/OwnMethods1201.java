package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import java.lang.reflect.Method;
import javax.annotation.Nullable;

/**
 * One method a mod class declares itself, by name and signature. Reflection cannot answer that on a dedicated server for every class:
 * {@code getDeclaredMethod} makes the JVM load the types of all the methods of the class, and one method (or lambda) that names a client class makes the
 * dist cleaner refuse, whichever method was asked for. A method handle lookup resolves the asked method alone.
 */
public final class OwnMethods1201 {
    private OwnMethods1201() {
    }

    /**
     * The method {@code owner} itself declares with that name and these parameters, or null. {@code returns} is its return type, used only when the class
     * cannot be reflected; otherwise the return type is not compared, as with {@code getDeclaredMethod}.
     */
    @Nullable
    public static MethodHandle declared(Class<?> owner, String name, Class<?> returns, Class<?>... params) {
        try {
            Method m = owner.getDeclaredMethod(name, params);
            m.setAccessible(true);
            return MethodHandles.lookup().unreflect(m);
        } catch (NoSuchMethodException e) {
            return null;
        } catch (IllegalAccessException | RuntimeException | LinkageError e) {
            return resolved(owner, name, MethodType.methodType(returns, params));
        }
    }

    /** The virtual method of exactly that type {@code owner} itself declares, or null; no other method of the class is looked at. */
    @Nullable
    public static MethodHandle resolved(Class<?> owner, String name, MethodType type) {
        try {
            MethodHandles.Lookup lookup = MethodHandles.privateLookupIn(owner, MethodHandles.lookup());
            MethodHandle handle = lookup.findVirtual(owner, name, type);
            return lookup.revealDirect(handle).getDeclaringClass() == owner ? handle : null;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return null;
        }
    }

    /** Calls the method on the receiver; what it throws comes through unchanged (a checked exception as the cause of an IllegalStateException). */
    public static Object invoke(MethodHandle method, Object receiver, Object... args) {
        Object[] all = new Object[args.length + 1];
        all[0] = receiver;
        System.arraycopy(args, 0, all, 1, args.length);
        try {
            return method.invokeWithArguments(all);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }
}
