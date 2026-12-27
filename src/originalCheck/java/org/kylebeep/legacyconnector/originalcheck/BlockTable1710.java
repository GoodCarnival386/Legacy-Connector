package org.kylebeep.legacyconnector.originalcheck;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.TreeMap;
import org.kylebeep.legacyconnector.loader.LegacyVersion;

/**
 * Corrects the block rows of {@code v1_7_10/vanilla-objects.tsv} from the official 1.7.10 client: {@code BlockTable1710 <client jar> <tsv>}. The oracle that
 * wrote the table ran the original's classes on the shim's materials and items of that time. Columns 12 to 19 (map colour, drops, opacity, drawing) are asked
 * again, column 20 holds the answers the blocks give without a world: {@code key=value} pairs, plain numbers, flags and registry names.
 */
public final class BlockTable1710 {
    private static final String BLOCK = "net.minecraft.block.Block", WORLD = "net.minecraft.world.World", VIEW = "net.minecraft.world.IBlockAccess";
    private static Side o;

    public static void main(String[] args) throws Throwable {
        var out = new java.io.PrintStream(System.out, true, StandardCharsets.UTF_8);
        org.apache.logging.log4j.core.config.Configurator.setAllLevels("", org.apache.logging.log4j.Level.OFF);
        o = new Side("original", new OriginalClasses(Path.of(args[0]), LegacyVersion.V1_7_10), "");
        Boot.both(o, "1.7.10");
        Registered registered = new Registered(o);
        List<String> next = new ArrayList<>();
        Map<Integer, Integer> changed = new TreeMap<>();
        for (String line : Files.readAllLines(Path.of(args[1]))) {
            String[] p = line.split("\t", -1);
            if (!p[0].equals("block")) {
                next.add(line);
                continue;
            }
            Object b = registered.of(BLOCK, p[1]).in(o);
            String[] q = Arrays.copyOf(p, 21);
            set(q, 12, metas(m -> number(call(b, "getMapColor", new String[] {"int"}, m), "colorIndex")));
            set(q, 13, metas(m -> call(b, "damageDropped", new String[] {"int"}, m)));
            String[] drops = p[14].split(",", -1);
            for (int m = 0; m < 16; m++) {
                String d = drop(b, m);
                if (d != null) drops[m] = d;
            }
            q[14] = String.join(",", drops);
            set(q, 15, () -> {
                Set<Object> seen = new HashSet<>();
                for (int seed = 0; seed < 200; seed++) seen.add(call(b, "quantityDropped", new String[] {"java.util.Random"}, new Random(seed * 7919L)));
                return seen.size() == 1 ? seen.iterator().next() : null;
            });
            set(q, 16, () -> call(b, "isOpaqueCube", new String[0]));
            set(q, 17, () -> call(b, "renderAsNormalBlock", new String[0]));
            set(q, 18, () -> call(b, "getRenderType", new String[0]));
            set(q, 19, () -> call(b, "getRenderBlockPass", new String[0]));
            q[20] = more(b);
            for (int i = 2; i < 20; i++) {
                if (q[i].equals(p[i])) continue;
                changed.merge(i, 1, Integer::sum);
                if (changed.get(i) < 40) out.println(p[1] + " " + i + ": " + brief(p[i]) + " -> " + brief(q[i]));
            }
            next.add(String.join("\t", q));
        }
        Files.write(Path.of(args[1]), (String.join("\n", next) + "\n").getBytes(StandardCharsets.UTF_8));
        out.println("changed by column: " + changed);
        Runtime.getRuntime().halt(0);
    }

    private interface Ask {
        Object get() throws ReflectiveOperationException;
    }

    private interface PerMeta {
        Object get(int meta) throws ReflectiveOperationException;
    }

    /** The answers without a world; what is the shim's own answer already is left out. */
    private static String more(Object b) {
        Map<String, String> v = new TreeMap<>();
        String whole = "0.0,0.0,0.0,1.0,1.0,1.0", bounds = text(() -> bounds(b));
        if (!whole.equals(bounds)) v.put("bounds", bounds);
        String solid = text(() -> relative(call(b, "getCollisionBoundingBoxFromPool", new String[] {WORLD, "int", "int", "int"}, null, 8, 64, 8)));
        if (solid != null && !solid.equals(bounds)) v.put("solid", solid);
        String item = text(() -> {
            call(b, "setBlockBoundsForItemRender", new String[0]);
            return bounds(b);
        });
        if (item != null && !item.equals(bounds)) v.put("item", item);
        String ao = text(() -> call(b, "getAmbientOcclusionLightValue", new String[0]));
        if (ao != null) v.put("shade", ao);
        flag(v, "fixed", "0", () -> declares(b, "setBlockBoundsBasedOnState", VIEW, "int", "int", "int") ? null : true);
        flag(v, "power", "0", () -> call(b, "canProvidePower", new String[0]));
        flag(v, "stats", "1", () -> call(b, "getEnableStats", new String[0]));
        flag(v, "full", "", () -> call(b, "isFullBlock", new String[0]));
        flag(v, "comparator", "0", () -> call(b, "hasComparatorInputOverride", new String[0]));
        flag(v, "tick", "10", () -> call(b, "tickRate", new String[] {WORLD}, (Object) null));
        flag(v, "walk", "", () -> call(b, "getBlocksMovement", new String[] {VIEW, "int", "int", "int"}, null, 8, 64, 8));
        flag(v, "pick", "=", () -> name(b, call(b, "getItem", new String[] {WORLD, "int", "int", "int"}, null, 8, 64, 8)));
        List<String> all = new ArrayList<>();
        v.forEach((k, x) -> all.add(k + "=" + x));
        return String.join(";", all);
    }

    private static void flag(Map<String, String> v, String key, String usual, Ask a) {
        String s = text(a);
        if (s != null && !s.equals(usual)) v.put(key, s);
    }

    private static String bounds(Object b) throws ReflectiveOperationException {
        StringBuilder box = new StringBuilder();
        for (String f : new String[] {"MinX", "MinY", "MinZ", "MaxX", "MaxY", "MaxZ"}) box.append(box.isEmpty() ? "" : ",").append(((Double) call(b, "getBlockBounds" + f, new String[0])).floatValue());
        return box.toString();
    }

    private static String relative(Object box) throws ReflectiveOperationException {
        if (box == null) return "-";
        StringBuilder s = new StringBuilder();
        for (String f : new String[] {"minX", "minY", "minZ", "maxX", "maxY", "maxZ"}) {
            s.append(s.isEmpty() ? "" : ",").append((float) ((double) box.getClass().getField(f).get(box) - (f.endsWith("Y") ? 64 : 8)));
        }
        return s.toString();
    }

    private static Object number(Object x, String field) throws ReflectiveOperationException {
        Field f = x.getClass().getField(field);
        return f.get(x);
    }

    private static void set(String[] row, int column, Ask a) {
        String s = text(a);
        if (s != null) row[column] = s;
    }

    private static Ask metas(PerMeta a) {
        return () -> {
            StringBuilder s = new StringBuilder();
            for (int m = 0; m < 16; m++) s.append(m == 0 ? "" : ",").append(a.get(m));
            return s;
        };
    }

    private static String text(Ask a) {
        try {
            Object x = a.get();
            return x == null ? null : x instanceof Boolean b ? b ? "1" : "0" : x.toString();
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null; // it needs more than there is here
        }
    }

    /** What it drops when that is the same every time: "=" its own item, "-" nothing. */
    private static String drop(Object b, int meta) {
        Set<String> seen = new HashSet<>();
        for (int seed = 0; seed < 200; seed++) {
            int s = seed;
            seen.add(text(() -> name(b, call(b, "getItemDropped", new String[] {"int", "java.util.Random", "int"}, meta, new Random(s * 7919L), s % 4))));
        }
        return seen.size() == 1 ? seen.iterator().next() : null;
    }

    private static String name(Object b, Object item) throws ReflectiveOperationException {
        if (item == null) return "-";
        Class<?> type = o.type("net.minecraft.item.Item");
        if (item == type.getMethod("getItemFromBlock", o.type(BLOCK)).invoke(null, b)) return "=";
        Object registry = type.getField("itemRegistry").get(null);
        return registry.getClass().getMethod("getNameForObject", Object.class).invoke(registry, item).toString();
    }

    private static String brief(String s) {
        String[] p = s.split(",");
        return p.length == 16 && new HashSet<>(Arrays.asList(p)).size() == 1 ? p[0] + " (all)" : s;
    }

    /** Whether the block's class or one between it and Block answers the method itself. */
    private static boolean declares(Object b, String name, String... types) throws ReflectiveOperationException {
        for (Class<?> c = b.getClass(); c != o.type(BLOCK); c = c.getSuperclass()) {
            for (Method m : c.getDeclaredMethods()) if (m.getName().equals(name) && Arrays.equals(m.getParameterTypes(), o.types(types))) return true;
        }
        return false;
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

    private BlockTable1710() {}
}
