package org.kylebeep.legacyconnector.core.worldgen;

import java.io.IOException;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.jar.JarFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/** Translated legacy jars ({@code checkLegacyMod -PkeepDir}) for {@link WorldSim}: finds the classes with terrain code and makes them without the game's mod loading. */
public final class SimMods {
    public record Handler(String owner, String method, boolean isStatic) {}

    public final URLClassLoader loader;
    private final Map<String, ClassNode> classes = new HashMap<>();

    public SimMods(List<Path> jars) throws IOException {
        var urls = new ArrayList<URL>();
        for (Path jar : jars) {
            urls.add(jar.toUri().toURL());
            try (var file = new JarFile(jar.toFile())) {
                for (var entry : file.stream().filter(e -> e.getName().endsWith(".class") && !e.getName().startsWith("META-INF/")).toList()) {
                    var node = new ClassNode();
                    new ClassReader(file.getInputStream(entry).readAllBytes()).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                    if (!node.name.startsWith("legacyconnector/")) classes.put(node.name, node);
                }
            }
        }
        loader = new URLClassLoader(urls.toArray(new URL[0]), SimMods.class.getClassLoader());
    }

    /**
     * What a mod does before its terrain code can run, from {@code setup.txt} beside its jar: a line {@code class.staticField method} calls the method of the
     * object in that field with {@code argument} (the pre-init event, which mods load their options with); a line {@code class.arrayField = class.staticField}
     * fills the empty places of the array with that object, for a mod's blocks and items, which are not registered here; a class name alone loads that class, where the order of loading matters, and {@code <field> new} fills an empty field with an object nobody built (a silent logger).
     */
    public void setup(Path folder, Object argument) throws IOException {
        Path file = folder.resolve("setup.txt");
        if (!java.nio.file.Files.exists(file)) return;
        for (String line : java.nio.file.Files.readAllLines(file)) {
            if (line.isBlank() || line.startsWith("#")) continue;
            String[] words = line.trim().split(" +");
            if (words.length == 2 && words[1].equals("new")) {
                try {
                    int dot = words[0].lastIndexOf('.');
                    var field = Class.forName(words[0].substring(0, dot), false, loader).getDeclaredField(words[0].substring(dot + 1));
                    field.setAccessible(true);
                    if (field.get(null) == null) field.set(null, bare(field.getType()));
                    System.out.println("SIM   setup " + line);
                } catch (ReflectiveOperationException | LinkageError e) {
                    System.out.println("SIM   setup " + line + " failed: " + root(e));
                }
                continue;
            }
            if (words.length == 1) {
                try {
                    Class.forName(words[0], true, loader);
                    System.out.println("SIM   setup " + line);
                } catch (ReflectiveOperationException | LinkageError e) {
                    System.out.println("SIM   setup " + line + " failed: " + root(e));
                }
                continue;
            }
            // class.* = class.staticField: every empty static field of the class that can hold the object
            if (words.length == 3 && words[1].equals("=") && words[0].endsWith(".*")) {
                try {
                    Object with = value(words[2]);
                    int filled = 0;
                    for (var f : Class.forName(words[0].substring(0, words[0].length() - 2), true, loader).getDeclaredFields()) {
                        if (!java.lang.reflect.Modifier.isStatic(f.getModifiers()) || java.lang.reflect.Modifier.isFinal(f.getModifiers()) || !f.getType().isInstance(with)) continue;
                        f.setAccessible(true);
                        if (f.get(null) != null) continue;
                        f.set(null, with);
                        filled++;
                    }
                    System.out.println("SIM   setup " + line + ": " + filled);
                } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                    System.out.println("SIM   setup " + line + " failed: " + root(e));
                }
                continue;
            }
            if (words.length == 3 && words[1].equals("=")) {
                try {
                    Object array = value(words[0]), with = value(words[2]);
                    for (int i = 0; i < java.lang.reflect.Array.getLength(array); i++) {
                        if (java.lang.reflect.Array.get(array, i) == null) java.lang.reflect.Array.set(array, i, with);
                    }
                    System.out.println("SIM   setup " + line);
                } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                    System.out.println("SIM   setup " + line + " failed: " + root(e));
                }
                continue;
            }
            try {
                Object on = value(words[0]);
                java.lang.reflect.Method bare = null;
                for (var m : on.getClass().getMethods()) if (m.getName().equals(words[1]) && m.getParameterCount() == 0) bare = m;
                if (bare != null) bare.invoke(on);
                else on.getClass().getMethod(words[1], argument.getClass()).invoke(on, argument);
                System.out.println("SIM   setup " + line);
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                System.out.println("SIM   setup " + line + " failed: " + root(e));
            }
        }
    }

    private Object value(String staticField) throws ReflectiveOperationException {
        int dot = staticField.lastIndexOf('.');
        var field = Class.forName(staticField.substring(0, dot), true, loader).getDeclaredField(staticField.substring(dot + 1));
        field.setAccessible(true);
        return field.get(null);
    }

    /** The mods' own classes below {@code root} (internal name) that can be made; {@code inherit} looks a class the jars do not have up in the layer. */
    public List<String> below(String root) {
        var out = new ArrayList<String>();
        for (var node : classes.values()) {
            if ((node.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_INTERFACE)) != 0) continue;
            for (var up = node; up != null; up = classes.get(up.superName)) {
                if (root.equals(up.superName)) {
                    out.add(node.name.replace('/', '.'));
                    break;
                }
            }
        }
        out.sort(null);
        return out;
    }

    /** The one object of each class of the jars that implements {@code root} (internal name) and whose name contains {@code which}. */
    public Map<String, Object> implementing(String root, String which) {
        var out = new java.util.TreeMap<String, Object>();
        for (var node : classes.values()) {
            if ((node.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_INTERFACE)) != 0 || !node.name.contains(which) || !is(node, root)) continue;
            String name = node.name.replace('/', '.');
            try {
                var type = Class.forName(name, true, loader);
                Object one = null;
                for (var f : type.getDeclaredFields()) {
                    if (f.getType() != type || !java.lang.reflect.Modifier.isStatic(f.getModifiers())) continue;
                    f.setAccessible(true);
                    one = f.get(null);
                }
                out.put(name, one != null ? one : make(type, 0));
            } catch (Throwable e) {
                System.out.println("SIM   " + name + " cannot be made: " + root(e));
            }
        }
        return out;
    }

    private boolean is(ClassNode node, String root) {
        for (; node != null; node = classes.get(node.superName)) for (String i : node.interfaces) {
            if (i.equals(root) || classes.get(i) != null && is(classes.get(i), root)) return true;
        }
        return false;
    }

    /** Methods that take exactly the event {@code desc} and are marked as handlers. */
    public List<Handler> handlers(String desc) {
        var out = new ArrayList<Handler>();
        for (var node : classes.values()) for (MethodNode m : node.methods) {
            if (!m.desc.equals("(" + desc + ")V") || m.visibleAnnotations == null || m.visibleAnnotations.stream().noneMatch(a -> a.desc.contains("SubscribeEvent"))) continue;
            out.add(new Handler(node.name.replace('/', '.'), m.name, (m.access & Opcodes.ACC_STATIC) != 0));
        }
        return out;
    }

    /** Puts {@code made} where the mod keeps it: the static fields that get a new object of its class anywhere in the jars. */
    public void keep(Object made) {
        String name = made.getClass().getName().replace('.', '/');
        for (var node : classes.values()) for (MethodNode m : node.methods) {
            boolean fresh = false;
            for (AbstractInsnNode i : m.instructions) {
                if (i instanceof TypeInsnNode t && t.getOpcode() == Opcodes.NEW && t.desc.equals(name)) fresh = true;
                if (!fresh || !(i instanceof FieldInsnNode f) || f.getOpcode() != Opcodes.PUTSTATIC) continue;
                fresh = false;
                try {
                    var field = Class.forName(f.owner.replace('/', '.'), true, loader).getDeclaredField(f.name);
                    field.setAccessible(true);
                    if (field.getType().isInstance(made)) field.set(null, made);
                } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                    System.out.println("SIM   cannot keep it in " + f.owner + "." + f.name + ": " + root(e));
                }
            }
        }
    }

    /** A new object of the class with numbers for its ids, or an empty one when its constructor needs the game. */
    public Object make(Class<?> type, int id) throws Exception {
        Throwable why = null;
        for (var c : type.getDeclaredConstructors()) {
            var values = new Object[c.getParameterCount()];
            for (int i = 0; i < values.length; i++) {
                var p = c.getParameterTypes()[i];
                values[i] = p == int.class ? (Object) id : p == boolean.class ? (Object) false : p == float.class ? (Object) 0.5F : p == String.class ? "sim"
                        : p.getSimpleName().equals("BiomeProperties") ? p.getConstructor(String.class).newInstance(type.getSimpleName()) : null;
            }
            try {
                c.setAccessible(true);
                return c.newInstance(values);
            } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
                why = e;
            }
        }
        System.out.println("SIM   " + type.getSimpleName() + " made without its constructor: " + root(why));
        return bare(type);
    }

    /** An object of the class that no constructor ran for: every field is empty. */
    private static Object bare(Class<?> type) throws ReflectiveOperationException {
        var unsafe = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        unsafe.setAccessible(true);
        return ((sun.misc.Unsafe) unsafe.get(null)).allocateInstance(type);
    }

    public static String root(Throwable e) { if (Boolean.getBoolean("sim.trace")) e.printStackTrace(System.out);
        while (e != null && e.getCause() != null && e.getCause() != e) e = e.getCause();
        return e + (e == null || e.getStackTrace().length == 0 ? "" : " at " + e.getStackTrace()[0]);
    }
}
