package org.kylepitcock.legacyconnector.loader.transform;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Classes that a forward stage turned into interfaces ({@code mc-interfaces.txt} of the stage: one class per line, in the host's names). 1.19.3 made
 * {@code Registry}, {@code WritableRegistry} and {@code DefaultedRegistry} interfaces; a 1.19.2 mod calls their methods with {@code invokevirtual} and a
 * {@code Methodref}, which the JVM rejects against an interface ({@code IncompatibleClassChangeError}). The call keeps its owner, name and descriptor; only
 * the opcode and the "owner is an interface" flag change. Method handles likewise.
 * <p>
 * A line may name a second class, the class that took the old one's place ({@code CraftingContainer TransientCraftingContainer}, 1.20): a mod class that
 * extended the old class extends that one, and its {@code new}/{@code super(...)}/{@code super.m()} calls on the old class go to it (same constructors).
 */
public final class StageInterfaces {
    private static final Map<String, Set<String>> BY_SOURCE = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Map<String, Map<String, String>> SUCCESSORS = new java.util.concurrent.ConcurrentHashMap<>();
    private static final Map<String, Map<String, String>> STAND_INS = new java.util.concurrent.ConcurrentHashMap<>();

    /** Interfaces that a forward stage turned into classes ({@code mc-uninterfaces.txt}): 1.19 made {@code MutableComponent} a class. */
    private static final String UNINTERFACES = "mc-uninterfaces.txt";

    private StageInterfaces() {}

    /** The classes that became interfaces on the way from {@code source} to the host. */
    static Set<String> of(String source) {
        return read(source, "mc-interfaces.txt");
    }

    /** The interfaces that became classes on the way from {@code source} to the host. */
    static Set<String> classesOf(String source) {
        return read(source, UNINTERFACES);
    }

    private static Set<String> read(String source, String file) {
        return BY_SOURCE.computeIfAbsent(source + "|" + file, k -> {
            Set<String> out = new HashSet<>();
            if (file.equals("mc-interfaces.txt")) read(source, out, new java.util.HashMap<>());
            else {
                for (ForwardStage stage : ForwardStage.chainFrom(source)) {
                    try (InputStream in = stage.open(file)) {
                        if (in == null) continue;
                        for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                            String name = l.strip();
                            if (!name.isEmpty() && !name.startsWith("#")) out.add(name.split("\\s+")[0]);
                        }
                    } catch (IOException e) {
                        throw new IllegalStateException("Corrupt table " + stage.resource(file), e);
                    }
                }
            }
            return Set.copyOf(out);
        });
    }

    /**
     * For the interfaces that became classes on the way from {@code source}: the layer class a mod class that implemented one extends instead, where
     * {@code mc-uninterfaces.txt} names one (second column).
     */
    static Map<String, String> standInsOf(String source) {
        return STAND_INS.computeIfAbsent(source, v -> {
            Map<String, String> out = new java.util.HashMap<>();
            for (ForwardStage stage : ForwardStage.chainFrom(v)) {
                try (InputStream in = stage.open(UNINTERFACES)) {
                    if (in == null) continue;
                    for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                        String line = l.strip();
                        if (line.isEmpty() || line.startsWith("#")) continue;
                        String[] cols = line.split("\\s+");
                        if (cols.length > 2) throw new IllegalStateException("Corrupt line in " + stage.resource(UNINTERFACES) + ": " + line);
                        if (cols.length == 2) out.put(cols[0], cols[1]);
                    }
                } catch (IOException e) {
                    throw new IllegalStateException("Corrupt table " + stage.resource(UNINTERFACES), e);
                }
            }
            return Map.copyOf(out);
        });
    }

    /** For the classes that became interfaces on the way from {@code source}: the class that took their place, where the table names one. */
    static Map<String, String> successors(String source) {
        return SUCCESSORS.computeIfAbsent(source, v -> {
            Map<String, String> out = new java.util.HashMap<>();
            read(v, new HashSet<>(), out);
            return Map.copyOf(out);
        });
    }

    private static void read(String source, Set<String> names, Map<String, String> successors) {
        for (ForwardStage stage : ForwardStage.chainFrom(source)) {
            try (InputStream in = stage.open("mc-interfaces.txt")) {
                if (in == null) continue;
                for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                    String line = l.strip();
                    if (line.isEmpty() || line.startsWith("#")) continue;
                    String[] cols = line.split("\\s+");
                    if (cols.length > 2) throw new IllegalStateException("Corrupt line in " + stage.resource("mc-interfaces.txt") + ": " + line);
                    names.add(cols[0]);
                    if (cols.length == 2) successors.put(cols[0], cols[1]);
                }
            } catch (IOException e) {
                throw new IllegalStateException("Corrupt table " + stage.resource("mc-interfaces.txt"), e);
            }
        }
    }

    /** Fixes the calls and handles of one class (names already the host's); returns how many changed. */
    static int apply(ClassNode node, String source) {
        return reparent(node, successors(source)) + apply(node, of(source)) + applyClasses(node, classesOf(source), standInsOf(source));
    }

    /**
     * The reverse: calls with {@code invokeinterface} (and an {@code InterfaceMethodref}) on a type that is a class now become {@code invokevirtual};
     * {@code invokestatic}/{@code invokespecial} only lose the interface flag. Method handles likewise.
     * <p>
     * A mod class that implemented one of them (1.18.2's {@code Tag.Entry}, now the class {@code TagEntry}) would fail to load ("can not implement ...,
     * because it is not an interface"), and with it every class that only names it (an {@code instanceof} check). The class drops that interface (and its
     * generic signature, which names it): it loads, it is no longer one of them, and code that hands it over as one fails where it does so.
     * <p>
     * Where the table names a stand-in for the interface ({@code standIns}) and the class extended nothing else (a class, not an interface), it extends
     * the stand-in instead, which is a subclass of the new class that calls the class's 1.18.2 methods: it is one of them again
     * ({@code LegacyTagEntry1182}: a mod's own {@code Tag.Entry} kind is a {@code TagEntry} the 1.21.1 tag loader resolves through the mod's code).
     */
    static int applyClasses(ClassNode node, Set<String> classes) {
        return applyClasses(node, classes, Map.of());
    }

    static int applyClasses(ClassNode node, Set<String> classes, Map<String, String> standIns) {
        if (classes.isEmpty()) return 0;
        int n = 0;
        if (node.interfaces != null) {
            String standIn = null;
            for (String i : node.interfaces) if (classes.contains(i) && standIns.containsKey(i)) standIn = standIns.get(i);
            if (node.interfaces.removeIf(classes::contains)) {
                node.signature = null;
                n++;
                if (standIn != null && "java/lang/Object".equals(node.superName) && (node.access & Opcodes.ACC_INTERFACE) == 0) n += extendInstead(node, standIn);
            }
        }
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode call) {
                    if (!call.itf || !classes.contains(call.owner)) continue;
                    call.itf = false;
                    if (call.getOpcode() == Opcodes.INVOKEINTERFACE) call.setOpcode(Opcodes.INVOKEVIRTUAL);
                    n++;
                } else if (insn instanceof InvokeDynamicInsnNode indy) {
                    for (int i = 0; i < indy.bsmArgs.length; i++) {
                        if (!(indy.bsmArgs[i] instanceof Handle h) || !h.isInterface() || !classes.contains(h.getOwner())) continue;
                        int tag = h.getTag() == Opcodes.H_INVOKEINTERFACE ? Opcodes.H_INVOKEVIRTUAL : h.getTag();
                        indy.bsmArgs[i] = new Handle(tag, h.getOwner(), h.getName(), h.getDesc(), false);
                        n++;
                    }
                }
            }
        }
        return n;
    }

    /**
     * The class extends {@code standIn} instead of {@code Object}: its constructors' {@code super()} (the {@code Object.<init>} call that is not that of
     * a {@code new Object()} in the constructor) goes to the stand-in's no-argument constructor.
     */
    private static int extendInstead(ClassNode node, String standIn) {
        node.superName = standIn;
        int n = 1;
        for (MethodNode m : node.methods) {
            if (!m.name.equals("<init>") || m.instructions == null) continue;
            int pendingNew = 0;
            for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof org.objectweb.asm.tree.TypeInsnNode t && t.getOpcode() == Opcodes.NEW && t.desc.equals("java/lang/Object")) {
                    pendingNew++;
                } else if (insn instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKESPECIAL && call.owner.equals("java/lang/Object")
                        && call.name.equals("<init>")) {
                    if (pendingNew > 0) {
                        pendingNew--;
                    } else {
                        call.owner = standIn;
                        n++;
                    }
                }
            }
        }
        return n;
    }

    /**
     * A mod class whose super class became an interface extends the class that took its place; its own {@code new}, {@code super(...)} and
     * {@code super.m()} on the old class go to that class. Runs before the interface pass, which would otherwise mark those calls as interface calls.
     */
    static int reparent(ClassNode node, Map<String, String> successors) {
        String to = node.superName == null ? null : successors.get(node.superName);
        if (to == null) return 0;
        String from = node.superName;
        node.superName = to;
        int n = 1;
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode call && call.getOpcode() == Opcodes.INVOKESPECIAL && call.owner.equals(from)) {
                    call.owner = to;
                    call.itf = false;
                    n++;
                } else if (insn instanceof org.objectweb.asm.tree.TypeInsnNode t && t.getOpcode() == Opcodes.NEW && t.desc.equals(from)) {
                    t.desc = to;
                    n++;
                }
            }
        }
        return n;
    }

    static int apply(ClassNode node, Set<String> interfaces) {
        if (interfaces.isEmpty()) return 0;
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            for (AbstractInsnNode insn = m.instructions.getFirst(); insn != null; insn = insn.getNext()) {
                if (insn instanceof MethodInsnNode call) {
                    if (call.itf || !interfaces.contains(call.owner)) continue;
                    call.itf = true;
                    if (call.getOpcode() == Opcodes.INVOKEVIRTUAL) call.setOpcode(Opcodes.INVOKEINTERFACE);
                    n++;
                } else if (insn instanceof InvokeDynamicInsnNode indy) {
                    for (int i = 0; i < indy.bsmArgs.length; i++) {
                        if (!(indy.bsmArgs[i] instanceof Handle h) || h.isInterface() || !interfaces.contains(h.getOwner())) continue;
                        int tag = h.getTag() == Opcodes.H_INVOKEVIRTUAL ? Opcodes.H_INVOKEINTERFACE : h.getTag();
                        if (tag < Opcodes.H_INVOKEVIRTUAL) continue; // field handles
                        indy.bsmArgs[i] = new Handle(tag, h.getOwner(), h.getName(), h.getDesc(), true);
                        n++;
                    }
                }
            }
        }
        return n;
    }
}
