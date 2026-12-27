package org.kylebeep.legacyconnector.core.worldgen;

import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.IntInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * What the code of a legacy generator says about it, read once per class: from its {@code generate} on through the mod classes it calls.
 *
 * <ul>
 * <li>Static fields it sets for the time of its run: one it stores a constant and something else in ({@code safeRem = true; world.setBlock(...);
 * safeRem = false}, HBM's silo with a flag of another class). A run that is stopped ({@link StoppedRun}) does not come to its second store.</li>
 * <li>Lists and maps it clears itself: they hold what one run works with, and a stopped one leaves it to the next.</li>
 * <li>Whether it places ore veins with the game's own class for them.</li>
 * </ul>
 */
final class GeneratorCode {
    /** The methods a run starts in, by the names mods' jars have here. */
    private static final Set<String> START = Set.of("generate", "func_76484_a", "func_180709_b", "addComponentParts", "func_74875_a", "generateSurface", "generateNether");
    /** So many methods are read at most: the rest of a mod that runs its whole machinery from its generator is not. */
    static final int MOST = 1500;

    /** A field by the class that declares it. */
    record Spot(String owner, String name) {}

    /** What the code says, by names. */
    record Read(Set<Spot> switches, Set<Spot> cleared, boolean veins, int methods) {}

    /** The same as fields of the running game. Instance fields are the generator's own. */
    record Facts(List<Field> switches, List<Field> cleared, boolean veins) {
        static final Facts NONE = new Facts(List.of(), List.of(), false);
    }

    private static final ClassValue<Facts> FACTS = new ClassValue<>() {
        @Override
        protected Facts computeValue(Class<?> type) {
            try {
                Read read = read(Type.getInternalName(type), name -> file(type, name));
                return new Facts(fields(type, read.switches), fields(type, read.cleared), read.veins);
            } catch (RuntimeException | LinkageError e) {
                return Facts.NONE; // unreadable: nothing is known
            }
        }
    };

    private GeneratorCode() {}

    static Facts of(Object generator) {
        return FACTS.get(OwnedGenerator.classOf(generator));
    }

    /** Whether the generator's code places ore veins with {@code WorldGenMinable}, alone or beside other things. */
    static boolean veins(Object generator) {
        return of(generator).veins;
    }

    private static byte[] file(Class<?> generator, String name) {
        if (!ofAMod(name)) return null;
        try (InputStream in = generator.getResourceAsStream("/" + name + ".class")) {
            return in == null ? null : in.readAllBytes();
        } catch (IOException e) {
            return null;
        }
    }

    private static boolean ofAMod(String name) {
        for (String other : new String[] {"java/", "javax/", "net/minecraft/", "net/minecraftforge/", "net/neoforged/", "cpw/mods/", "legacyconnector/", "org/kylebeep/",
                "com/google/", "com/mojang/", "org/apache/", "org/lwjgl/", "scala/", "kotlin/"}) {
            if (name.startsWith(other)) return false;
        }
        return true;
    }

    private static List<Field> fields(Class<?> generator, Set<Spot> spots) {
        List<Field> out = new ArrayList<>();
        for (Spot spot : spots) {
            try {
                Field f = Class.forName(spot.owner.replace('/', '.'), false, generator.getClassLoader()).getDeclaredField(spot.name);
                if (Modifier.isFinal(f.getModifiers()) && !Collection.class.isAssignableFrom(f.getType()) && !Map.class.isAssignableFrom(f.getType())) continue;
                f.setAccessible(true);
                out.add(f);
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                // this one stays as the run left it
            }
        }
        return List.copyOf(out);
    }

    /** {@code bytes}: a mod class's file by internal name, null for a class that is none. */
    static Read read(String generator, Function<String, byte[]> bytes) {
        return new Reader(generator, bytes).read();
    }

    private record Code(ClassNode node, Map<String, MethodNode> methods) {}

    private record Body(Code in, MethodNode method) {}

    private static final class Reader {
        private final String generator;
        private final Function<String, byte[]> bytes;
        private final Map<String, Code> classes = new HashMap<>();
        private final Set<String> own = new LinkedHashSet<>();
        private final Set<MethodNode> seen = new HashSet<>();
        private final ArrayDeque<Body> open = new ArrayDeque<>();
        /** By static field: the constants it is set to, and {@link #OTHER} for anything else. */
        private final Map<Spot, Set<Object>> stored = new LinkedHashMap<>();
        private final Set<Spot> cleared = new LinkedHashSet<>();
        private boolean veins;
        private static final Object OTHER = new Object(), NULL = new Object();

        Reader(String generator, Function<String, byte[]> bytes) {
            this.generator = generator;
            this.bytes = bytes;
        }

        Read read() {
            for (String c = generator; code(c) != null && own.add(c); c = code(c).node.superName) { }
            for (String c : own) {
                for (MethodNode m : code(c).methods.values()) {
                    if (START.contains(m.name)) add(find(generator, m.name + m.desc));
                    // the veins are often made with the generator and kept in its fields
                    else if (m.name.equals("<init>") || m.name.equals("<clinit>")) for (AbstractInsnNode i : m.instructions) noteVein(i);
                }
            }
            while (!open.isEmpty() && seen.size() < MOST) visit(open.poll());
            Set<Spot> switches = new LinkedHashSet<>();
            stored.forEach((field, values) -> {
                if (values.size() > 1) switches.add(field); // two different values, so one of them is a constant
            });
            return new Read(switches, cleared, veins, seen.size());
        }

        private void visit(Body body) {
            for (AbstractInsnNode i : body.method.instructions) {
                noteVein(i);
                if (i instanceof FieldInsnNode f && f.getOpcode() == Opcodes.PUTSTATIC) {
                    Spot field = declared(f);
                    if (field != null) stored.computeIfAbsent(field, k -> new HashSet<>()).add(constant(i));
                } else if (i instanceof MethodInsnNode call) {
                    if (call.name.equals("clear") && call.desc.equals("()V") && previous(i) instanceof FieldInsnNode f && holdsValues(f)) {
                        Spot field = declared(f);
                        if (field != null) cleared.add(field);
                    }
                    // a method of the generator as the generator has it, else as the class named has it
                    add(find(call.getOpcode() == Opcodes.INVOKEVIRTUAL && own.contains(call.owner) ? generator : call.owner, call.name + call.desc));
                } else if (i instanceof InvokeDynamicInsnNode lambda) {
                    for (Object arg : lambda.bsmArgs) if (arg instanceof org.objectweb.asm.Handle h) add(find(h.getOwner(), h.getName() + h.getDesc()));
                }
            }
        }

        /** A static field, or one of the generator itself. */
        private boolean holdsValues(FieldInsnNode f) {
            return f.getOpcode() == Opcodes.GETSTATIC || f.getOpcode() == Opcodes.GETFIELD && own.contains(f.owner);
        }

        private void noteVein(AbstractInsnNode i) {
            if (veins) return;
            String type = i instanceof MethodInsnNode call ? call.owner : i instanceof TypeInsnNode made && i.getOpcode() == Opcodes.NEW ? made.desc : null;
            if (type == null) return;
            for (int depth = 0; type != null && depth < 8; depth++) {
                if (type.endsWith("/WorldGenMinable")) {
                    veins = true;
                    return;
                }
                Code code = code(type);
                type = code == null ? null : code.node.superName;
            }
        }

        private void add(Body body) {
            if (body != null && seen.add(body.method)) open.add(body);
        }

        private Body find(String from, String method) {
            for (String c = from; code(c) != null; c = code(c).node.superName) {
                MethodNode m = code(c).methods.get(method);
                if (m != null) return new Body(code(c), m);
            }
            return null;
        }

        private Spot declared(FieldInsnNode f) {
            for (String c = f.owner; code(c) != null; c = code(c).node.superName) {
                for (var field : code(c).node.fields) if (field.name.equals(f.name) && field.desc.equals(f.desc)) return new Spot(c, f.name);
            }
            return null; // not a mod's
        }

        private Code code(String name) {
            if (name == null) return null;
            if (classes.containsKey(name)) return classes.get(name);
            Code code = null;
            byte[] file = bytes.apply(name);
            if (file != null) {
                try {
                    var node = new ClassNode();
                    new ClassReader(file).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                    var methods = new LinkedHashMap<String, MethodNode>();
                    for (MethodNode m : node.methods) methods.put(m.name + m.desc, m);
                    code = new Code(node, methods);
                } catch (RuntimeException e) {
                    // unreadable: as a class of the game
                }
            }
            classes.put(name, code);
            return code;
        }

        private static AbstractInsnNode previous(AbstractInsnNode i) {
            return i.getPrevious();
        }

        /** The constant a store stores, {@link #OTHER} for a value that is worked out or depends on a branch (a label comes between). */
        private static Object constant(AbstractInsnNode store) {
            AbstractInsnNode i = previous(store);
            // a = b = false: the constant, a copy of it, two stores
            while (i != null && i.getOpcode() == Opcodes.PUTSTATIC && previous(i) != null && previous(i).getOpcode() == Opcodes.DUP) i = previous(i);
            while (i != null && i.getOpcode() == Opcodes.DUP) i = previous(i);
            if (i == null) return OTHER;
            int op = i.getOpcode();
            if (op == Opcodes.ACONST_NULL) return NULL;
            if (op >= Opcodes.ICONST_M1 && op <= Opcodes.ICONST_5) return op - Opcodes.ICONST_0;
            if (op >= Opcodes.LCONST_0 && op <= Opcodes.DCONST_1) return "op" + op;
            if (i instanceof IntInsnNode number && op != Opcodes.NEWARRAY) return number.operand;
            if (i instanceof LdcInsnNode ldc) return ldc.cst;
            return OTHER;
        }
    }
}
