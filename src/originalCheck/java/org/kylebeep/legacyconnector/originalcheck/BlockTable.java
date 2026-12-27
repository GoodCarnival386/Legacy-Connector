package org.kylebeep.legacyconnector.originalcheck;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;
import org.kylebeep.legacyconnector.loader.LegacyVersion;

/**
 * Corrects the block rows of {@code vanilla-1122.tsv} from the official 1.12.2 client: {@code BlockTable <client jar> <tsv>}. Only the keys that follow from
 * the materials and that Forge leaves as they are: the oracle which wrote the table had the shim's materials of that time under the original's blocks. The
 * other keys (replaceable, hardness, light, ...) are the answers under Forge, which mods got, and stay. Plain numbers and flags. Prints what changed, by key.
 */
public final class BlockTable {
    private static final String BLOCK = "net.minecraft.block.Block", STATE = "net.minecraft.block.state.IBlockState", VIEW = "net.minecraft.world.IBlockAccess", POS = "net.minecraft.util.math.BlockPos";
    private static Side o;

    public static void main(String[] args) throws Exception {
        var out = new java.io.PrintStream(System.out, true, StandardCharsets.UTF_8);
        org.apache.logging.log4j.core.config.Configurator.setAllLevels("", org.apache.logging.log4j.Level.OFF);
        o = new Side("original", new OriginalClasses(Path.of(args[0]), LegacyVersion.V1_12_2), "");
        Boot.both(o, "1.12.2");
        Registered registered = new Registered(o);
        List<String> lines = new ArrayList<>(Files.readAllLines(Path.of(args[1])));
        Map<String, Integer> changed = new TreeMap<>();
        Map<String, Map<String, Map<String, String>>> rows = new LinkedHashMap<>();
        List<String> kept = new ArrayList<>();
        for (String line : lines) {
            String[] p = line.split("\t");
            if (!p[0].equals("B")) {
                kept.add(line);
                continue;
            }
            Map<String, String> v = new TreeMap<>();
            for (int i = 3; i < p.length; i++) v.put(p[i].substring(0, p[i].indexOf('=')), p[i].substring(p[i].indexOf('=') + 1));
            rows.computeIfAbsent(p[1], k -> new LinkedHashMap<>()).put(p[2], v);
        }
        List<String> body = new ArrayList<>();
        for (Object key : registered.keys(BLOCK)) if (!rows.containsKey(key.toString())) out.println("no row: " + key);
        for (var row : rows.entrySet()) {
            Object b;
            try {
                b = registered.of(BLOCK, row.getKey()).in(o);
            } catch (Throwable e) {
                throw new IllegalStateException(row.getKey(), e);
            }
            Map<String, String> all = row.getValue().get("*"), wide = wide(b), zero = null;
            Map<String, Map<String, String>> next = new LinkedHashMap<>();
            Map<String, String> star = new TreeMap<>(all);
            put(row.getKey(), star, wide, changed, out);
            for (int meta = 0; meta < 16; meta++) {
                Object state;
                try {
                    state = call(b, "getStateFromMeta", new String[] {"int"}, meta);
                    if ((int) call(b, "getMetaFromState", new String[] {STATE}, state) != meta) continue;
                } catch (ReflectiveOperationException e) {
                    continue;
                }
                Map<String, String> now = values(b, state);
                if (meta == 0) {
                    zero = new TreeMap<>(star);
                    put(row.getKey(), zero, now, changed, out);
                    next.put("*", zero);
                    continue;
                }
                Map<String, String> before = new TreeMap<>(zero == null ? star : all);
                before.keySet().removeAll(wide.keySet());
                before.putAll(row.getValue().getOrDefault(Integer.toString(meta), Map.of()));
                put(row.getKey() + "#" + meta, before, now, changed, out);
                Map<String, String> base = zero == null ? star : zero, diff = new TreeMap<>();
                for (var e : before.entrySet()) if (!e.getValue().equals(base.get(e.getKey()))) diff.put(e.getKey(), e.getValue());
                if (!diff.isEmpty()) next.put(Integer.toString(meta), diff);
            }
            if (zero == null) next.put("*", star);
            var first = next.remove("*");
            body.add(line(row.getKey(), "*", first));
            for (var e : next.entrySet()) body.add(line(row.getKey(), e.getKey(), e.getValue()));
        }
        int at = 0;
        while (kept.get(at).startsWith("#")) at++;
        kept.addAll(at, body);
        Files.write(Path.of(args[1]), (String.join("\n", kept) + "\n").getBytes(StandardCharsets.UTF_8));
        out.println("changed: " + changed);
        Runtime.getRuntime().halt(0);
    }

    private static String line(String block, String meta, Map<String, String> v) {
        return "B\t" + block + "\t" + meta + "\t" + v.entrySet().stream().map(e -> e.getKey() + "=" + e.getValue()).collect(Collectors.joining("\t"));
    }

    private static void put(String where, Map<String, String> row, Map<String, String> now, Map<String, Integer> changed, java.io.PrintStream out) {
        for (var e : now.entrySet()) {
            String usual = e.getKey().equals("breaking") ? "0" : e.getKey().equals("collideLiquid") ? "1" : null;
            if (e.getValue().equals(usual) && !row.containsKey(e.getKey())) continue; // the shim's answer without a value
            String old = row.put(e.getKey(), e.getValue());
            if (e.getValue().equals(old) || old == null && where.contains("#")) continue;
            changed.merge(e.getKey(), 1, Integer::sum);
            if (changed.get(e.getKey()) < 4) out.println(where + " " + e.getKey() + ": " + old + " -> " + e.getValue());
        }
    }

    private static Object call(Object b, String name, String[] types, Object... args) throws ReflectiveOperationException {
        for (Class<?> c = b.getClass(); c != null; c = c.getSuperclass()) {
            try {
                Method m = c.getDeclaredMethod(name, o.types(types));
                m.setAccessible(true);
                return m.invoke(b, args);
            } catch (NoSuchMethodException e) {
                // above
            }
        }
        throw new NoSuchMethodException(name);
    }

    private static Object field(Object b, String name) throws ReflectiveOperationException {
        Field f = o.type(BLOCK).getDeclaredField(name);
        f.setAccessible(true);
        return f.get(b);
    }

    private interface Ask {
        Object get() throws ReflectiveOperationException;
    }

    private static void ask(Map<String, String> v, String key, Ask a) {
        try {
            String s = text(a.get());
            if (s != null) v.put(key, s);
        } catch (ReflectiveOperationException e) {
            // it needs more than there is here
        }
    }

    private static String text(Object x) throws ReflectiveOperationException {
        if (x == null) return null;
        if (x instanceof Boolean b) return b ? "1" : "0";
        String type = o.nameOf(x.getClass());
        if (type.endsWith(".AxisAlignedBB")) {
            StringBuilder box = new StringBuilder();
            for (String f : new String[] {"minX", "minY", "minZ", "maxX", "maxY", "maxZ"}) box.append(box.isEmpty() ? "" : ",").append(x.getClass().getField(f).get(x));
            return box.toString();
        }
        if (type.endsWith(".MapColor")) {
            Field f = x.getClass().getField("colorIndex");
            f.setAccessible(true);
            return f.get(x).toString();
        }
        return String.valueOf(x);
    }

    /** What it drops when that is the same every time: "=" its own item, "-" nothing. */
    private static String drop(Object b, Object state) throws ReflectiveOperationException {
        Class<?> item = o.type("net.minecraft.item.Item");
        Object own = item.getMethod("getItemFromBlock", o.type(BLOCK)).invoke(null, b), air = o.type("net.minecraft.init.Items").getField("AIR").get(null);
        java.util.Set<Object> seen = new java.util.HashSet<>();
        for (int seed = 0; seed < 200; seed++) {
            try {
                Object x = call(b, "getItemDropped", new String[] {STATE, "java.util.Random", "int"}, state, new java.util.Random(seed * 7919L), seed % 4);
                seen.add(x == null ? air : x);
            } catch (ReflectiveOperationException e) {
                return null;
            }
        }
        if (seen.size() != 1) return null;
        Object x = seen.iterator().next(), registry = item.getField("REGISTRY").get(null);
        if (x == air) return "-";
        return x == own ? "=" : registry.getClass().getMethod("getNameForObject", Object.class).invoke(registry, x).toString();
    }

    private static Object box(Object x) {
        return x == null ? "-" : x;
    }

    private static Map<String, String> wide(Object b) {
        Map<String, String> v = new TreeMap<>();
        ask(v, "nbField", () -> field(b, "useNeighborBrightness"));
        ask(v, "translField", () -> field(b, "translucent"));
        ask(v, "spawn", () -> call(b, "canSpawnInBlock", new String[0]));
        return v;
    }

    private static Map<String, String> values(Object b, Object state) throws ReflectiveOperationException {
        Map<String, String> v = new TreeMap<>();
        Object view = view(state), at = o.type(POS).getConstructor(int.class, int.class, int.class).newInstance(8, 64, 8);
        ask(v, "map", () -> call(b, "getMapColor", new String[] {STATE, VIEW, POS}, state, view, at));
        for (String[] m : new String[][] {{"transl", "isTranslucent"}, {"nb", "getUseNeighborBrightness"}, {"breaking", "hasCustomBreakingProgress"}}) {
            ask(v, m[0], () -> call(b, m[1], new String[] {STATE}, state));
        }
        // boxes that need no world (those which ask it throw without one) and are the same everywhere (flowers stand off the middle)
        Object elsewhere = o.type(POS).getConstructor(int.class, int.class, int.class).newInstance(23, 70, -41);
        ask(v, "bb", () -> {
            Object box = call(b, "getBoundingBox", new String[] {STATE, VIEW, POS}, state, null, at);
            return box.equals(call(b, "getBoundingBox", new String[] {STATE, VIEW, POS}, state, null, elsewhere)) ? box : null;
        });
        if (v.containsKey("bb")) ask(v, "cbb", () -> box(call(b, "getCollisionBoundingBox", new String[] {STATE, VIEW, POS}, state, null, at)));
        String drop = drop(b, state);
        if (drop != null) v.put("drop", drop);
        ask(v, "collideLiquid", () -> call(b, "canCollideCheck", new String[] {STATE, "boolean"}, state, true));
        return v;
    }

    /** The state at 8, 64, 8, stone below it and air around. */
    private static Object view(Object state) throws ReflectiveOperationException {
        Class<?> type = o.type(VIEW), blocks = o.type("net.minecraft.init.Blocks");
        Method normal = o.type(BLOCK).getMethod("getDefaultState");
        Object air = normal.invoke(blocks.getField("AIR").get(null)), stone = normal.invoke(blocks.getField("STONE").get(null));
        InvocationHandler h = (proxy, m, a) -> {
            if (a != null && a.length > 0 && a[0] != null && m.getName().matches("getBlockState|isAirBlock")) {
                int x = (int) a[0].getClass().getMethod("getX").invoke(a[0]), y = (int) a[0].getClass().getMethod("getY").invoke(a[0]), z = (int) a[0].getClass().getMethod("getZ").invoke(a[0]);
                Object s = x == 8 && z == 8 ? y == 64 ? state : y == 63 ? stone : air : air;
                return m.getName().equals("getBlockState") ? s : s == air;
            }
            return m.getReturnType() == int.class ? (Object) 0 : m.getReturnType() == boolean.class ? (Object) false : null;
        };
        return Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[] {type}, h);
    }

    private BlockTable() {}
}
