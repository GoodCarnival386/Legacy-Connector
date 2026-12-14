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
 */
public final class StageInterfaces {
    private static final Map<String, Set<String>> BY_SOURCE = new java.util.concurrent.ConcurrentHashMap<>();

    private StageInterfaces() {}

    /** The classes that became interfaces on the way from {@code source} to the host. */
    static Set<String> of(String source) {
        return BY_SOURCE.computeIfAbsent(source, v -> {
            Set<String> out = new HashSet<>();
            for (ForwardStage stage : ForwardStage.chainFrom(v)) {
                try (InputStream in = stage.open("mc-interfaces.txt")) {
                    if (in == null) continue;
                    for (String l : new String(in.readAllBytes(), StandardCharsets.UTF_8).split("\\R")) {
                        String name = l.strip();
                        if (!name.isEmpty() && !name.startsWith("#")) out.add(name);
                    }
                } catch (IOException e) {
                    throw new IllegalStateException("Corrupt table " + stage.resource("mc-interfaces.txt"), e);
                }
            }
            return Set.copyOf(out);
        });
    }

    /** Fixes the calls and handles of one class (names already the host's); returns how many changed. */
    static int apply(ClassNode node, String source) {
        return apply(node, of(source));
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
