package org.kylebeep.legacyconnector.loader.transform;

import java.util.Map;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * A baked model's own caches. Many mods' models keep the quads they made in an ordinary map in a field (21 mods of the All the Mods 9 pack, static or one
 * per model) and fill it from {@code getQuads}, which every chunk meshing thread calls: two threads that fill it at once break it, at random. Where a model
 * class makes such a map for a field of its own, in a constructor or its static initializer, it gets the same kind of map with a lock on every call
 * ({@code core.client.ModelCacheMaps}, subclasses of the maps they replace, so the field's type and all calls stay).
 * <p>
 * Left alone: {@code EnumMap} (one fixed array, nothing to break), maps that are thread-safe already, a mod's own map classes, and caches kept in a class
 * that is no model.
 */
final class ModelCaches {
    static final String BAKED_MODEL = "net/minecraft/client/resources/model/BakedModel";
    static final String BAKED_MODEL_1122 = "net/minecraft/client/renderer/block/model/IBakedModel";
    static final String MAPS = "org/kylebeep/legacyconnector/core/client/ModelCacheMaps$";

    /** The map class to its locked subclass, and the constructors the subclass has. */
    private record Locked(String name, String... constructors) {}

    private static final Map<String, Locked> LOCKED = Map.of(
            "java/util/HashMap", new Locked("Hash", "()V", "(I)V", "(IF)V", "(Ljava/util/Map;)V"),
            "java/util/LinkedHashMap", new Locked("Linked", "()V", "(I)V", "(IF)V"),
            "java/util/IdentityHashMap", new Locked("Identity", "()V", "(I)V"),
            "java/util/WeakHashMap", new Locked("Weak", "()V", "(I)V", "(IF)V"),
            "java/util/TreeMap", new Locked("Tree", "()V", "(Ljava/util/Comparator;)V"),
            "it/unimi/dsi/fastutil/objects/Object2ObjectOpenHashMap", new Locked("Open", "()V", "(I)V", "(IF)V"),
            "it/unimi/dsi/fastutil/objects/Object2ObjectOpenCustomHashMap", new Locked("OpenCustom", "(Lit/unimi/dsi/fastutil/Hash$Strategy;)V",
                    "(ILit/unimi/dsi/fastutil/Hash$Strategy;)V", "(IFLit/unimi/dsi/fastutil/Hash$Strategy;)V"),
            "it/unimi/dsi/fastutil/ints/Int2ObjectOpenHashMap", new Locked("IntOpen", "()V", "(I)V", "(IF)V"),
            "it/unimi/dsi/fastutil/ints/Int2ObjectArrayMap", new Locked("IntArray", "()V", "(I)V"));

    /** Guava's {@code Maps.newHashMap()} and the like, which mods of that time wrote for {@code new HashMap<>()}. */
    private static final java.util.Set<String> GUAVA = java.util.Set.of("newHashMap", "newLinkedHashMap", "newIdentityHashMap", "newTreeMap");

    private ModelCaches() {}

    /** Gives {@code node}, which {@code isModel} says is a baked model, locked maps for its own fields; returns how many. */
    static int apply(ClassNode node, java.util.function.Predicate<String> isModel) {
        if (node.name.startsWith("org/kylebeep/") || !makesMap(node) || !isModel.test(node.name)) return 0;
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null || !m.name.equals("<init>") && !m.name.equals("<clinit>")) continue;
            for (AbstractInsnNode in : m.instructions.toArray()) {
                if (in instanceof FieldInsnNode f && (f.getOpcode() == Opcodes.PUTFIELD || f.getOpcode() == Opcodes.PUTSTATIC) && f.owner.equals(node.name)
                        && previous(f) instanceof MethodInsnNode made && lock(m, made)) n++;
            }
        }
        return n;
    }

    /** Asked before the hierarchy: most classes make no map for a field. */
    private static boolean makesMap(ClassNode node) {
        for (MethodNode m : node.methods) {
            if (m.instructions == null || !m.name.equals("<init>") && !m.name.equals("<clinit>")) continue;
            for (AbstractInsnNode in = m.instructions.getFirst(); in != null; in = in.getNext()) {
                if (in instanceof MethodInsnNode c && (locked(c) != null || factory(c) != null)) return true;
            }
        }
        return false;
    }

    private static Locked locked(MethodInsnNode call) {
        if (call.getOpcode() != Opcodes.INVOKESPECIAL || !call.name.equals("<init>")) return null;
        Locked l = LOCKED.get(call.owner);
        return l != null && java.util.List.of(l.constructors()).contains(call.desc) ? l : null;
    }

    private static Locked factory(MethodInsnNode call) {
        if (call.getOpcode() != Opcodes.INVOKESTATIC || !call.owner.equals("com/google/common/collect/Maps") || !GUAVA.contains(call.name)
                || !call.desc.startsWith("()")) return null;
        return LOCKED.get(Type.getReturnType(call.desc).getInternalName());
    }

    private static boolean lock(MethodNode m, MethodInsnNode made) {
        Locked l = factory(made);
        if (l != null) {
            m.instructions.insertBefore(made, new TypeInsnNode(Opcodes.NEW, MAPS + l.name()));
            m.instructions.insertBefore(made, new InsnNode(Opcodes.DUP));
            m.instructions.set(made, new MethodInsnNode(Opcodes.INVOKESPECIAL, MAPS + l.name(), "<init>", "()V", false));
            m.maxStack++;
            return true;
        }
        l = locked(made);
        if (l == null) return false;
        // the NEW of this constructor call: skips maps of the same class made for its arguments
        int inner = 0;
        for (AbstractInsnNode in = made.getPrevious(); in != null; in = in.getPrevious()) {
            if (in instanceof MethodInsnNode c && c.name.equals("<init>") && c.owner.equals(made.owner)) inner++;
            if (in instanceof TypeInsnNode t && t.getOpcode() == Opcodes.NEW && t.desc.equals(made.owner) && inner-- == 0) {
                t.desc = MAPS + l.name();
                made.owner = MAPS + l.name();
                return true;
            }
        }
        return false;
    }

    private static AbstractInsnNode previous(AbstractInsnNode in) {
        in = in.getPrevious();
        while (in != null && in.getOpcode() < 0) in = in.getPrevious();   // labels, line numbers, frames
        return in;
    }
}
