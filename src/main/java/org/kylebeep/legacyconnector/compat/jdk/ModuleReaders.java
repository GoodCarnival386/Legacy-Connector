package org.kylebeep.legacyconnector.compat.jdk;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import sun.misc.Unsafe;

/**
 * {@code ModuleReader.list()} for the module readers of NeoForge's jars. SecureJarHandler's reader returns null from {@code list()},
 * although the JDK contract requires a stream; classpath scanners that legacy mods bundle (ClassGraph, which Solaris and others use)
 * call it reflectively to enumerate a module and fail the whole scan on null. The very same mounted SecureJar is enumerated instead,
 * with its union and filtering semantics (the fields are read after opening their package to this helper). No game classes are
 * referenced: this also runs in the legacy coremod pass, before the game layer exists.
 */
@SuppressWarnings({"deprecation", "removal"})
public final class ModuleReaders {
    private static final String SECURE_JAR_READER = "cpw.mods.cl.JarModuleFinder$JarModuleReader";
    private static final Unsafe UNSAFE;

    static {
        try {
            Field f = Unsafe.class.getDeclaredField("theUnsafe");
            f.setAccessible(true);
            UNSAFE = (Unsafe) f.get(null);
        } catch (ReflectiveOperationException e) {
            throw new ExceptionInInitializerError(e);
        }
    }

    private ModuleReaders() {}

    /**
     * {@code Method.invoke} of the legacy coremod pass: the call itself, with a SecureJar reader's {@code list()} answered. Java 8 had no
     * module boundary and the original caller sat next to the method (ClassGraph calling a public method of its own package-private
     * class): when this helper may not call it, it is made accessible as the caller could, and called again.
     */
    public static Object invoke(Method method, Object target, Object... args) throws IllegalAccessException, InvocationTargetException {
        try {
            return restoreList(method, target, args, method.invoke(target, args));
        } catch (IllegalAccessException inaccessible) {
            if (!open(method.getDeclaringClass()) || !method.trySetAccessible()) throw inaccessible;
            return restoreList(method, target, args, method.invoke(target, args));
        }
    }

    /** Opens the class's package to this helper (the reflective access a Java 8 caller had); true when it is open. */
    static boolean open(Class<?> owner) {
        Module target = owner.getModule();
        Module recipient = ModuleReaders.class.getModule();
        String packageName = owner.getPackageName();
        if (!target.isNamed() || target.isOpen(packageName, recipient)) return true;
        try {
            Field lookupField = java.lang.invoke.MethodHandles.Lookup.class.getDeclaredField("IMPL_LOOKUP");
            java.lang.invoke.MethodHandles.Lookup trusted = (java.lang.invoke.MethodHandles.Lookup) UNSAFE.getObject(
                    UNSAFE.staticFieldBase(lookupField), UNSAFE.staticFieldOffset(lookupField));
            java.lang.invoke.MethodHandle addOpens = trusted.findVirtual(Module.class, "implAddOpens",
                    java.lang.invoke.MethodType.methodType(void.class, String.class, Module.class));
            addOpens.invoke(target, packageName, recipient);
            return target.isOpen(packageName, recipient);
        } catch (Throwable denied) {
            return false;
        }
    }

    static Object read(Field field, Object owner) throws IllegalAccessException {
        if (!open(field.getDeclaringClass()) || !field.trySetAccessible()) throw new IllegalAccessException("cannot read " + field);
        return field.get(owner);
    }

    /**
     * The entries of each jar as listed the first time: a mounted jar does not change, and a mod's class path scanner lists every module again for
     * each scan it makes (Solaris a dozen times while it starts). Given up when memory runs short.
     */
    private static final java.util.Map<cpw.mods.jarhandling.SecureJar, java.lang.ref.SoftReference<java.util.List<String>>> LISTINGS =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    static java.util.List<String> listing(cpw.mods.jarhandling.SecureJar jar) throws java.io.IOException {
        var known = LISTINGS.get(jar);
        java.util.List<String> entries = known == null ? null : known.get();
        if (entries != null) return entries;
        java.nio.file.Path root = jar.getRootPath();
        try (var files = java.nio.file.Files.walk(root)) {
            entries = files.filter(java.nio.file.Files::isRegularFile).map(path -> root.relativize(path).toString().replace('\\', '/')).toList();
        }
        LISTINGS.put(jar, new java.lang.ref.SoftReference<>(entries));
        return entries;
    }

    /** {@code result} unless it is the null a SecureJar module reader's {@code list()} returned: then the jar's entries as a stream. */
    static Object restoreList(Method method, Object target, Object[] args, Object result) throws InvocationTargetException {
        if (result != null || target == null || !method.getName().equals("list") || (args != null && args.length != 0)
                || !target.getClass().getName().equals(SECURE_JAR_READER)) return result;
        try {
            Object provider = read(target.getClass().getDeclaredField("jar"), target);
            if (provider == null) return null;
            cpw.mods.jarhandling.SecureJar owner = null;
            for (Field field : provider.getClass().getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers()) || !cpw.mods.jarhandling.SecureJar.class.isAssignableFrom(field.getType())) continue;
                Object value = read(field, provider);
                if (value instanceof cpw.mods.jarhandling.SecureJar jar && jar.moduleDataProvider() == provider) {
                    if (owner != null && owner != jar) return null;
                    owner = jar;
                }
            }
            if (owner == null) return null;
            // VirtualJar's provider has no resources: both findFile and open return Optional.empty().
            if (owner.getClass() == cpw.mods.jarhandling.VirtualJar.class) return java.util.stream.Stream.empty();
            return listing(owner).stream();
        } catch (ReflectiveOperationException | java.io.IOException | RuntimeException e) {
            throw new InvocationTargetException(e);
        }
    }
}
