package org.kylebeep.legacyconnector.originalcheck;

import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;

/**
 * Writes an answer as text that means the same in both worlds. An object of the game is described by what the original class lets a mod see: its public
 * fields and getters with plain answers, asked on both sides.
 */
final class Render {
    private static final int LIST_LIMIT = 48, DEPTH = 3;
    private final Side original, ours;
    private final Registered registered;
    /** What the original shows of its objects and ours lacks ("class.member"). */
    final Set<String> missing = new java.util.TreeSet<>();
    private final Map<String, List<String>> views = new HashMap<>();
    /** Set when something was compared by its kind only, because the original shows nothing of it. */
    boolean opaque;

    Render(Side original, Side ours, Registered registered) {
        this.registered = registered;
        this.original = original;
        this.ours = ours;
    }

    String text(Side side, Object v) {
        return text(side, v, 0);
    }

    static String plain(Object v) {
        if (v instanceof String s) return '"' + s.replace("\n", "\\n").replace("\u0000", "\\0") + '"';
        if (v instanceof Float f) return f + "F";
        if (v instanceof Long l) return l + "L";
        if (v instanceof Character c) return "'" + (c < 32 ? "\\u" + (int) c : c) + "'";
        return String.valueOf(v);
    }

    private String text(Side side, Object v, int depth) {
        if (v == null || v instanceof String || v instanceof Number && v.getClass().getName().startsWith("java.lang.") || v instanceof Boolean || v instanceof Character) return plain(v);
        if (v instanceof Random r) return "Random->" + r.nextLong();
        if (v instanceof Class<?> c) return "class " + side.nameOf(c);
        if (v instanceof io.netty.buffer.ByteBuf b) return "bytes" + java.util.Arrays.toString(io.netty.buffer.ByteBufUtil.getBytes(b)) + " read to " + b.readerIndex();
        String name = side.nameOf(v.getClass());
        if (v.getClass().isArray()) {
            StringBuilder b = new StringBuilder("[");
            int n = Array.getLength(v);
            for (int i = 0; i < n && i < 4096; i++) b.append(i == 0 ? "" : ", ").append(text(side, Array.get(v, i), depth + 1));
            return b.append(n > 4096 ? ", ... " + n + "]" : "]").toString();
        }
        String nbt = nbt(side, v, name, depth);
        if (nbt != null) return nbt;
        String enumName = enumName(v, name);
        if (enumName != null) return enumName;
        String one = side.isGameObject(v) ? registered(side, v) : null;
        if (one != null) return one;
        if (Side.isGame(name)) {
            if (depth >= DEPTH) return Expr.simple(name);
            String seen = view(side, v, name, depth);
            if (seen != null) return seen;
        }
        if (v instanceof Map<?, ?> m) {
            TreeMap<String, String> sorted = new TreeMap<>();
            for (var e : m.entrySet()) sorted.put(text(side, e.getKey(), depth + 1), text(side, e.getValue(), depth + 1));
            return sorted.toString();
        }
        if (v instanceof Map.Entry<?, ?> e) return text(side, e.getKey(), depth + 1) + "=" + text(side, e.getValue(), depth + 1);
        if (v instanceof Iterator<?> || v instanceof Iterable<?> && !name.startsWith("com.google.gson.")) {
            Iterator<?> it = v instanceof Iterator<?> i ? i : ((Iterable<?>) v).iterator();
            List<String> out = new ArrayList<>();
            while (out.size() < LIST_LIMIT && it.hasNext()) out.add(text(side, it.next(), depth + 1));
            // a plain registry is a hash map in the original: its order means nothing
            if (v instanceof Set<?> || name.endsWith(".RegistrySimple")) Collections.sort(out);
            return out + (v instanceof Collection<?> c ? "#" + c.size() : it.hasNext() ? "..." : "");
        }
        if (Side.isGame(name) || name.contains("$$Lambda")) {
            opaque = true;
            return "some " + Expr.simple(name.replaceAll("\\$\\$Lambda.*", " function"));
        }
        try {
            if (v.getClass().getMethod("toString").getDeclaringClass() != Object.class) return Expr.simple(name) + ":" + v;
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
        opaque = true;
        return "some " + Expr.simple(name);
    }

    /** Blocks, items and the like by their name, states and stacks by what they are made of. */
    private String registered(Side side, Object v) {
        String n = registered.name(side, v);
        if (n != null) return n;
        try {
            if (side.type("net.minecraft.item.ItemStack").isInstance(v)) {
                Class<?> c = side.type("net.minecraft.item.ItemStack");
                boolean old = !has(v, "getCount");
                Object item = c.getMethod("getItem").invoke(v), tag = c.getMethod("getTagCompound").invoke(v);
                Object count = old ? field(v, "stackSize") : c.getMethod("getCount").invoke(v);
                return "Stack(" + (item == null ? "nothing" : registered.name(side, item)) + " x" + count + " @" + c.getMethod("getItemDamage").invoke(v) + (tag == null ? "" : " " + text(side, tag, 1)) + ")";
            }
            if (side.has("net.minecraft.block.state.IBlockState") && side.type("net.minecraft.block.state.IBlockState").isInstance(v)) {
                Class<?> c = side.type("net.minecraft.block.state.IBlockState");
                Map<String, String> values = new TreeMap<>();
                for (var e : ((Map<?, ?>) c.getMethod("getProperties").invoke(v)).entrySet()) {
                    Method name = e.getKey().getClass().getMethod("getName");
                    name.setAccessible(true);
                    values.put(name.invoke(e.getKey()).toString(), String.valueOf(e.getValue()));
                }
                values.remove("meta"); // the layer's own, which carries the number; no block of the game has one of that name
                return "State(" + registered.name(side, c.getMethod("getBlock").invoke(v)) + " " + values + ")";
            }
        } catch (ReflectiveOperationException e) {
            return "one that cannot be read (" + (e.getCause() != null ? e.getCause() : e) + ")";
        }
        return null;
    }

    /** Constants by name; the shim keeps some of the old enums as classes with a name() of their own. */
    private static String enumName(Object v, String name) {
        if (v instanceof Enum<?> e) return e.name();
        if (!Side.isGame(name)) return null;
        try {
            Method m = v.getClass().getMethod("name");
            m.setAccessible(true);
            return v.getClass().getMethod("ordinal") != null && m.invoke(v) instanceof String s ? s : null;
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    private String betaNbt(Side side, Object v, String kind, int depth) {
        try {
            String key = plain(v.getClass().getMethod("getKey").invoke(v)) + "=";
            if (depth > 24 || kind.equals("End")) return key + kind;
            if (kind.equals("Compound")) {
                List<String> out = new ArrayList<>();
                for (Object e : (Collection<?>) v.getClass().getMethod("values").invoke(v)) out.add(text(side, e, depth + 1));
                Collections.sort(out);
                return key + "NBT" + out;
            }
            if (kind.equals("List")) {
                List<String> out = new ArrayList<>();
                int n = (int) v.getClass().getMethod("size").invoke(v);
                for (int i = 0; i < n; i++) out.add(text(side, v.getClass().getMethod("get", int.class).invoke(v, i), depth + 1));
                return key + "NBTList" + out;
            }
            return key + kind + ":" + text(side, v.getClass().getField("value").get(v), depth + 1);
        } catch (ReflectiveOperationException e) {
            return null;
        }
    }

    private String nbt(Side side, Object v, String name, int depth) {
        if (name.startsWith("net.minecraft.nbt.Nbt")) return betaNbt(side, v, name.substring("net.minecraft.nbt.Nbt".length()), depth);
        if (!name.startsWith("net.minecraft.nbt.NBTTag") || depth > 24) return null;
        String kind = name.substring("net.minecraft.nbt.NBTTag".length());
        try {
            switch (kind) {
                case "Compound" -> {
                    TreeMap<String, String> sorted = new TreeMap<>();
                    Method keys = keys(v);
                    for (Object k : (Set<?>) keys.invoke(v)) sorted.put(plain(k), text(side, v.getClass().getMethod("getTag", String.class).invoke(v, k), depth + 1));
                    return "NBT" + sorted;
                }
                case "List" -> {
                    Object copy = v.getClass().getMethod("copy").invoke(v);
                    int n = (int) v.getClass().getMethod("tagCount").invoke(v);
                    List<String> out = new ArrayList<>();
                    for (int i = 0; i < n; i++) out.add(text(side, copy.getClass().getMethod("removeTag", int.class).invoke(copy, 0), depth + 1));
                    return "NBTList" + out;
                }
                case "ByteArray" -> { return "NBT:" + text(side, v.getClass().getMethod(has(v, "getByteArray") ? "getByteArray" : "func_150292_c").invoke(v), depth + 1); }
                case "IntArray" -> { return "NBT:" + text(side, v.getClass().getMethod(has(v, "getIntArray") ? "getIntArray" : "func_150302_c").invoke(v), depth + 1); }
                // the value and not the text form, whose own differences belong to toString alone; the modern tags have no negative zero
                case "String" -> { return "NBTString:" + plain(v.getClass().getMethod(has(v, "getString") ? "getString" : "func_150285_a_").invoke(v)); }
                case "Double" -> { return "NBTDouble:" + (0.0D + (double) v.getClass().getMethod(has(v, "getDouble") ? "getDouble" : "func_150286_g").invoke(v)); }
                case "Float" -> { return "NBTFloat:" + (0.0F + (float) v.getClass().getMethod(has(v, "getFloat") ? "getFloat" : "func_150288_h").invoke(v)); }
                default -> { return "NBT" + kind + ":" + v; }
            }
        } catch (ReflectiveOperationException e) {
            return "NBT" + kind + " that cannot be read (" + (e.getCause() != null ? e.getCause() : e) + ")";
        }
    }

    private static Method keys(Object v) throws NoSuchMethodException {
        return v.getClass().getMethod(has(v, "getKeySet") ? "getKeySet" : "func_150296_c");
    }

    private static boolean has(Object v, String getter) {
        try {
            v.getClass().getMethod(getter);
            return true;
        } catch (NoSuchMethodException e) {
            return false;
        }
    }

    /** {@code null} when the original class shows nothing. */
    private String view(Side side, Object v, String name, int depth) {
        List<String> members = members(name, v.getClass(), side);
        if (members.isEmpty()) return null;
        Map<String, String> out = new LinkedHashMap<>();
        for (String m : members) {
            boolean method = m.endsWith("()");
            try {
                Object value;
                if (method) {
                    Method g = v.getClass().getMethod(m.substring(0, m.length() - 2));
                    g.setAccessible(true);
                    value = g.invoke(v);
                } else {
                    value = field(v, m);
                }
                out.put(m, text(side, value, depth + 1));
            } catch (ReflectiveOperationException e) {
                Throwable t = e.getCause() == null ? e : e.getCause();
                out.put(m, "throws " + (t instanceof IndexOutOfBoundsException ? "IndexOutOfBoundsException" : t.getClass().getSimpleName()));
            }
        }
        return Expr.simple(name) + out;
    }

    /** The shim keeps some old fields only as accessors, which the linker gives to mods in their place; the field itself is not kept up to date then. */
    private static Object field(Object v, String name) throws ReflectiveOperationException {
        for (Class<?> c = v.getClass(); c != null; c = c.getSuperclass()) {
            try {
                Method get = c.getDeclaredMethod("mcc$get$" + name, c);
                get.setAccessible(true);
                return get.invoke(null, v);
            } catch (NoSuchMethodException e) {
                // the next class up, or a field like any other
            }
        }
        Field f = v.getClass().getField(name);
        f.setAccessible(true);
        return f.get(v);
    }

    private List<String> members(String name, Class<?> actual, Side side) {
        List<String> known = views.get(name);
        if (known != null) return known;
        Class<?> c = null;
        // a class of the layer's own is seen as the nearest old class above it
        for (Class<?> k = actual; k != null && c == null; k = k.getSuperclass()) {
            try {
                String n = side.nameOf(k);
                if (Side.isGame(n)) c = original.type(n);
            } catch (ClassNotFoundException | LinkageError e) {
                // the next one up
            }
        }
        List<String> out = new ArrayList<>();
        if (c != null) {
            for (Field f : c.getFields()) if (!Modifier.isStatic(f.getModifiers()) && shown(f.getType())) out.add(f.getName());
            for (Method m : c.getMethods()) {
                if (Modifier.isStatic(m.getModifiers()) || m.getParameterCount() != 0 || m.isBridge() || !Side.isGame(m.getDeclaringClass().getName())) continue;
                if (m.getName().matches("(get|is|has)[A-Z].*") && !m.getName().matches("getNext.*|getRandom.*|getDamageLocation|getBlockMetadata") && shown(m.getReturnType()) && !out.contains(m.getName() + "()")) out.add(m.getName() + "()");
            }
            Collections.sort(out);
            String owner = original.nameOf(c);
            out.removeIf(m -> {
                if (has(owner, m)) return false;
                missing.add(owner + "." + m);
                return true;
            });
        }
        views.put(name, out);
        return out;
    }

    /** Whether our class has the field or getter. */
    private boolean has(String owner, String member) {
        try {
            Class<?> c = ours.type(owner);
            if (member.endsWith("()")) c.getMethod(member.substring(0, member.length() - 2));
            else c.getField(member);
            return true;
        } catch (ReflectiveOperationException | LinkageError e) {
            return false;
        }
    }

    private static boolean shown(Class<?> type) {
        return type.isPrimitive() && type != void.class || type == String.class || type.isEnum() || Side.isGame(type.getName()) || Number.class.isAssignableFrom(type)
                || List.class.isAssignableFrom(type) || type.isArray() || type == java.util.UUID.class;
    }
}
