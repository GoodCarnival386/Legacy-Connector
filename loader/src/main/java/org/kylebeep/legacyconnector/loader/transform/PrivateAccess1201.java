package org.kylebeep.legacyconnector.loader.transform;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Forge 1.20.1 shipped its own access transformers that opened many private Minecraft members (a mod's code reads {@code Minecraft.textureManager}, calls
 * {@code Level.getEntities()} and so on without a transformer of its own); NeoForge 1.21.1 opens a different set. A reference to a private or package-private
 * member of a game class that the jar does not declare itself becomes a line of the jar's access transformer file, so the reference links. The members come
 * from {@code mc-private.index.gz} (written by {@code McMembers1201Tool}).
 */
final class PrivateAccess1201 {
    private PrivateAccess1201() {}

    /** The access transformer lines (sorted, unique) for the references of these classes. */
    static Set<String> lines(List<ClassNode> nodes, Mc1201Hierarchy h) {
        Set<String> out = new TreeSet<>();
        Set<String> own = new java.util.HashSet<>();
        java.util.Map<String, ClassNode> byName = new java.util.HashMap<>();
        for (ClassNode n : nodes) {
            own.add(n.name);
            byName.put(n.name, n);
        }
        for (ClassNode n : nodes) {
            for (MethodNode m : n.methods) {
                if (m.instructions == null) continue;
                for (AbstractInsnNode in : m.instructions) {
                    // a field of a game class read through a class of the jar that inherits it (a minecart subclass's this.lerpSteps) counts as well
                    if (in instanceof FieldInsnNode f && (f.owner.startsWith("net/minecraft/") && !own.contains(f.owner)
                            || own.contains(f.owner) && !h.declaredByModOrPeer(f.owner, f.name, f.desc))) {
                        String declaring = declaring(h, f.owner, f.name + ":" + f.desc, true);
                        if (declaring == null) continue;
                        McMembers1201.Members hidden = McMembers1201.hidden(declaring);
                        if (hidden == null) continue;
                        String key = f.name + ":" + f.desc;
                        boolean isHidden = hidden.fields().contains(key);
                        boolean isHiddenFinal = hidden.fields().contains(key + "#f");
                        if (!isHidden && !isHiddenFinal) continue;
                        boolean write = f.getOpcode() == Opcodes.PUTFIELD || f.getOpcode() == Opcodes.PUTSTATIC;
                        out.add((write && isHiddenFinal ? "public-f " : "public ") + declaring.replace('/', '.') + " " + f.name);
                    } else if (in instanceof MethodInsnNode mi && mi.getOpcode() != Opcodes.INVOKEINTERFACE) {
                        method(out, h, own, mi.owner, mi.name, mi.desc);
                    } else if (in instanceof InvokeDynamicInsnNode dynamic) {
                        // a method reference (wolf::setCollarColor) names the member too
                        for (Object arg : dynamic.bsmArgs) {
                            if (arg instanceof Handle to && to.getTag() >= Opcodes.H_INVOKEVIRTUAL && to.getTag() <= Opcodes.H_NEWINVOKESPECIAL) {
                                method(out, h, own, to.getOwner(), to.getName(), to.getDesc());
                            }
                        }
                    }
                }
            }
        }
        return out;
    }

    /**
     * The line for a method, when the game hides it. As with fields, the reference may name a class of the jar that inherits it: a mod's own wolf calls
     * {@code this.setCollarColor(...)}, public up to 1.20.1.
     */
    private static void method(Set<String> out, Mc1201Hierarchy h, Set<String> own, String owner, String name, String desc) {
        if (own.contains(owner)) owner = name.startsWith("<") ? null : h.gameClassAbove(owner, name, desc);
        else if (!owner.startsWith("net/minecraft/")) return;
        if (owner == null) return;
        String key = name + desc;
        // a constructor is not inherited: only the named class's own one counts (1.14.4's new MaterialColor(id, colour), private now)
        String declaring = name.startsWith("<") ? owner : declaring(h, owner, key, false);
        if (declaring == null) return;
        McMembers1201.Members hidden = McMembers1201.hidden(declaring);
        if (hidden != null && hidden.methods().contains(key)) out.add("public " + declaring.replace('/', '.') + " " + key);
    }

    /** The first class up the super chain that declares the member (JVM resolution), or null. */
    private static String declaring(Mc1201Hierarchy h, String owner, String key, boolean field) {
        for (int depth = 0; owner != null && depth < 24; depth++) {
            McMembers1201.Members members = McMembers1201.get(owner);
            if (members != null && (field ? members.fields() : members.methods()).contains(key)) return owner;
            List<String> supers = h.supers(owner);
            owner = supers.isEmpty() ? null : supers.get(0);
        }
        return null;
    }
}
