package org.kylebeep.legacyconnector.core.worldgen;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * What the code of a legacy world generator builds, read from its class files. A generator is a structure when it places tile entities or names
 * loot, or writes blocks from many places in its code (a plant, ore or tree generator loops over a few writes).
 *
 * <p>Mods with many buildings write them through helpers of a base class of their own ({@code setBlockAndMetadata}, {@code placeChest}) and share
 * whole buildings between subclasses, so what counts is all the code a building runs: from {@code generate} on through its own class and the mod's
 * classes above it, each method as that building overrides it.
 */
final class StructureCode {
    /** Block writes a generator must make (call sites) to count as a structure without placing chests or spawners. */
    static final int WRITE_SITES = 12;
    private static final Set<String> WRITES = Set.of("setBlock", "setBlockToAir", "setBlockMetadataWithNotify", "func_147449_b",
            "func_147465_d", "func_147468_f", "func_72832_d", "func_72921_c", "func_94575_c",
            "setBlockState", "setBlockAndNotifyAdequately", "func_150516_a"); // 1.12.2, whose jars carry the readable names here
    private static final Set<String> START = Set.of("generate", "func_76484_a", "func_180709_b");

    private record Call(String owner, String method, boolean exact, boolean fixed) {}

    private static final class Body {
        int writes;
        boolean tiles;
        final List<Call> calls = new ArrayList<>();
    }

    private record Code(int writes, boolean tiles, Map<String, Body> methods) {}

    private static final Code NONE = new Code(0, false, Map.of());

    private final Function<String, byte[]> bytes;
    private final Map<String, String> parents;
    private final Map<String, Code> read = new HashMap<>();

    /** {@code bytes}: the class file of a mod class by internal name, or null; {@code parents}: the mods' classes to what they extend. */
    StructureCode(Function<String, byte[]> bytes, Map<String, String> parents) {
        this.bytes = bytes;
        this.parents = parents;
    }

    boolean buildsStructure(String name) {
        Code own = code(name);
        return own.tiles || own.writes >= WRITE_SITES || parents.containsKey(parents.get(name)) && buildsWithItsParents(name);
    }

    private boolean buildsWithItsParents(String name) {
        Set<Body> seen = new HashSet<>();
        ArrayDeque<Body> open = new ArrayDeque<>();
        for (String c = name; parents.containsKey(c); c = parents.get(c)) {
            for (String m : code(c).methods.keySet()) if (START.contains(m.substring(0, m.indexOf('(')))) add(find(name, m), seen, open);
        }
        int writes = 0;
        while (!open.isEmpty()) {
            Body body = open.pop();
            if (body.tiles) return true;
            writes += body.writes;
            for (Call call : body.calls) {
                Body to = target(name, call);
                if (to == null) continue;
                if (!code(name).methods.containsValue(to) && writesAt(call.method) && builds(name, to, new HashSet<>())) writes++;
                add(to, seen, open);
            }
            if (writes >= WRITE_SITES) return true;
        }
        return false;
    }

    private static void add(Body body, Set<Body> seen, ArrayDeque<Body> open) {
        if (body != null && seen.add(body)) open.push(body);
    }

    /** Whether a method is told where to write: a position, or three numbers. */
    private static boolean writesAt(String method) {
        String args = method.substring(method.indexOf('('), method.indexOf(')'));
        return args.contains("/BlockPos;") || args.replaceAll("L[^;]*;", "").chars().filter(c -> c == 'I').count() >= 3;
    }

    private boolean builds(String name, Body body, Set<Body> seen) {
        if (!seen.add(body)) return false;
        if (body.writes > 0) return true;
        for (Call call : body.calls) {
            Body to = target(name, call);
            if (to != null && builds(name, to, seen)) return true;
        }
        return false;
    }

    /** The code a call of the generator {@code name} runs when it is the generator's own or a static helper of its mod, else null. */
    private Body target(String name, Call call) {
        if (call.fixed) return find(call.owner, call.method);
        boolean own = false;
        for (String c = name; c != null && !own; c = parents.get(c)) own = c.equals(call.owner);
        return !own ? null : find(call.exact ? call.owner : name, call.method);
    }

    private Body find(String from, String method) {
        for (String c = from; parents.containsKey(c); c = parents.get(c)) {
            Body body = code(c).methods.get(method);
            if (body != null) return body;
        }
        return null;
    }

    private Code code(String name) {
        return read.computeIfAbsent(name, n -> {
            byte[] file = bytes.apply(n);
            if (file == null) return NONE;
            try {
                return read(file);
            } catch (RuntimeException e) {
                return NONE;
            }
        });
    }

    private static Code read(byte[] file) {
        Map<String, Body> methods = new HashMap<>();
        new ClassReader(file).accept(new ClassVisitor(Opcodes.ASM9) {
            @Override
            public MethodVisitor visitMethod(int access, String n, String desc, String sig, String[] ex) {
                if ((access & Opcodes.ACC_ABSTRACT) != 0) return null;
                Body body = new Body();
                methods.put(n + desc, body);
                return new MethodVisitor(Opcodes.ASM9) {
                    @Override
                    public void visitMethodInsn(int op, String owner, String m, String d, boolean itf) {
                        if (WRITES.contains(m)) body.writes++;
                        if (m.equals("getTileEntity") || m.equals("func_147438_o") || m.equals("setTileEntity") || m.equals("func_147455_a")
                                || m.equals("setLootTable") || owner.endsWith("/structure/template/Template") || owner.endsWith("/ChestGenHooks")
                                || owner.endsWith("/WeightedRandomChestContent")) body.tiles = true;
                        body.calls.add(new Call(owner, m + d, op == Opcodes.INVOKESPECIAL, op == Opcodes.INVOKESTATIC));
                    }

                    @Override
                    public void visitTypeInsn(int op, String type) {
                        if (type.endsWith("/TileEntityChest") || type.endsWith("/TileEntityMobSpawner")) body.tiles = true;
                    }
                };
            }
        }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        int writes = 0;
        boolean tiles = false;
        for (Body b : methods.values()) {
            writes += b.writes;
            tiles |= b.tiles;
        }
        return new Code(writes, tiles, methods);
    }
}
