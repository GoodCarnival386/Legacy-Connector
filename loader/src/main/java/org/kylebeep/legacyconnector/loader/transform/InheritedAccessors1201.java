package org.kylebeep.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * An {@code @Accessor} or {@code @Invoker} of a member that moved up into a super class of its target ({@code ClientPacketListener.minecraft} and
 * {@code ServerGamePacketListenerImpl.server}, declared by the common listeners since 1.20.2). Mixin looks for it among the target's own members only, finds
 * none and leaves the whole mixin out, so every cast to the interface failed. The accessor goes to an added mixin of the class that declares the member; the
 * mod's interface extends the added one (a mixin class: its target inherits the method), so its callers stay as they are.
 */
final class InheritedAccessors1201 {
    static final String SUFFIX = "$LcAbove";

    private InheritedAccessors1201() {}

    /** Moves such accessors of one mixin, which must stay in its config; returns how many. Static ones stay: an interface does not inherit static methods. */
    static int apply(ClassNode node, List<String> targets, Mc1201Hierarchy h, Mixin1201.Stats st) {
        if (targets.isEmpty()) return 0;
        boolean isInterface = (node.access & Opcodes.ACC_INTERFACE) != 0;
        Map<List<String>, List<MethodNode>> above = new LinkedHashMap<>();
        for (MethodNode m : node.methods) {
            List<String> owners = owners(m, targets, h);
            // code of a mixin class calls its accessor by name: it needs the one class that has it then
            if (owners != null && (isInterface || owners.size() == 1)) above.computeIfAbsent(owners, k -> new ArrayList<>()).add(m);
        }
        int moved = 0;
        int made = 0;
        for (var e : above.entrySet()) {
            ClassNode up = new ClassNode();
            up.version = node.version;
            up.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT | (isInterface ? Opcodes.ACC_INTERFACE : Opcodes.ACC_SUPER);
            up.name = node.name + SUFFIX + ++made;
            up.superName = "java/lang/Object";
            up.interfaces = new ArrayList<>();
            AnnotationNode mixin = new AnnotationNode(Mixin1201.MIXIN);
            mixin.values = new ArrayList<>(List.of("value", new ArrayList<>(e.getKey().stream().map(Type::getObjectType).toList())));
            up.invisibleAnnotations = new ArrayList<>(List.of(mixin));
            for (MethodNode m : e.getValue()) {
                m.access = m.access & ~Opcodes.ACC_PROTECTED | Opcodes.ACC_PUBLIC;
                up.methods.add(m);
            }
            node.methods.removeAll(e.getValue());
            Mixin1201.markFinalWritesMutable(up, e.getKey());
            if (isInterface) {
                if (node.interfaces == null) node.interfaces = new ArrayList<>();
                node.interfaces.add(up.name);
            } else {
                callAbove(node, e.getValue(), e.getKey().get(0));
            }
            st.addedNodes.add(up);
            st.addedClasses.computeIfAbsent(node.name, k -> new ArrayList<>()).add(up.name);
            st.repair.notes.add("Mixin " + node.name + ": accessor/invoker " + String.join(", ", e.getValue().stream().map(m -> m.name + m.desc).toList())
                    + " applies to " + String.join(", ", e.getKey()) + ", which declares the member in 1.21.1 (mixin " + up.name + ")");
            moved += e.getValue().size();
        }
        return moved;
    }

    private static void callAbove(ClassNode node, List<MethodNode> moved, String owner) {
        for (MethodNode m : node.methods) {
            for (AbstractInsnNode in : m.instructions) {
                if (in instanceof MethodInsnNode c && c.owner.equals(node.name) && moved.stream().anyMatch(a -> a.name.equals(c.name) && a.desc.equals(c.desc))) {
                    c.owner = owner;
                }
            }
        }
    }

    /** The classes that declare the accessor's member for the targets, when at least one target only inherits it; null when the accessor stays. */
    private static List<String> owners(MethodNode m, List<String> targets, Mc1201Hierarchy h) {
        if ((m.access & Opcodes.ACC_ABSTRACT) == 0 || (m.access & Opcodes.ACC_STATIC) != 0) return null;
        AnnotationNode a = AccessorNames1201.annotation(m);
        if (a == null) return null;
        String name = AccessorNames1201.value(a);
        if (name == null) name = AccessorNames1201.member(m, a);
        if (name == null || !name.matches("[\\w$]+")) return null;
        boolean method = a.desc.endsWith("/Invoker;");
        Type[] args = Type.getArgumentTypes(m.desc);
        Type result = Type.getReturnType(m.desc);
        String key;
        if (method) key = name + m.desc;
        else if (args.length == 1 && result.getSort() == Type.VOID) key = name + ":" + args[0].getDescriptor();
        else if (args.length == 0 && result.getSort() != Type.VOID) key = name + ":" + result.getDescriptor();
        else return null;
        Set<String> owners = new LinkedHashSet<>();
        boolean inherited = false;
        for (String target : targets) {
            String owner = Mixin1201.declaringClass(target, key, h, method);
            // an accessor interface can only target classes, and must not replace a method the class has
            if (owner == null || !Boolean.FALSE.equals(Mc1201Hierarchy.minecraftIsInterface(owner)) || McMembers1201.get(owner).methods().contains(m.name + m.desc)) return null;
            inherited |= !owner.equals(target);
            owners.add(owner);
        }
        return inherited ? List.copyOf(owners) : null;
    }
}
