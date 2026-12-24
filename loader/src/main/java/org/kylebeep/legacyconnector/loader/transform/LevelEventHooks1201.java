package org.kylebeep.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A mod's hooks of the game's {@code levelEvent} see the event's number and data as the mod's version had them (runtime {@code LevelEvents1201}): a stopped
 * record is 1010 without a disc up to 1.19.2, a door of an older mod has its own number. The handler keeps its shape and starts with the translation, so
 * captured locals, several targets and sugar stay as they are; what a {@code @WrapMethod} hands on becomes the game's again. The handlers of other injectors
 * see the numbers as they are sent.
 */
final class LevelEventHooks1201 {
    private static final Set<String> TARGETS = Set.of(LevelEvents1201Pass.RENDERER, "net/minecraft/server/level/ServerLevel", "net/minecraft/client/multiplayer/ClientLevel");
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;", WRAP = "Lcom/llamalad7/mixinextras/injector/wrapmethod/WrapMethod;";
    private static final String LOCAL = "Lcom/llamalad7/mixinextras/sugar/Local;", OPERATION = "Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;";
    private static final String WRAPS = "org/kylebeep/legacyconnector/v1_20_1/migrate/MethodWraps1201";

    private LevelEventHooks1201() {}

    /** After the selectors are 1.21.1's. Answers how many handlers changed. */
    static int apply(ClassNode node, int era, List<String> notes) {
        AnnotationNode mixin = Mixin1201.find(node.invisibleAnnotations, Mixin1201.MIXIN);
        if (mixin == null) mixin = Mixin1201.find(node.visibleAnnotations, Mixin1201.MIXIN);
        if (mixin == null || Mixin1201.targets(mixin).stream().noneMatch(TARGETS::contains)) return 0;
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null || m.instructions.size() == 0) continue;
            boolean wrap = hooks(m, WRAP);
            if (!wrap && !hooks(m, INJECT)) continue;
            Type[] args = Type.getArgumentTypes(m.desc);
            int[] slots = new int[args.length];
            int slot = (m.access & Opcodes.ACC_STATIC) != 0 ? 0 : 1;
            for (int i = 0; i < args.length; i++) {
                slots[i] = slot;
                slot += args[i].getSize();
            }
            int first = args.length > 0 && args[0].getDescriptor().equals(LevelEvents1201Pass.PLAYER) ? 1 : 0, type = -1, data = -1;
            if (args.length > first + 2 && args[first].getSort() == Type.INT && args[first + 1].getDescriptor().equals(LevelEvents1201Pass.POS) && args[first + 2].getSort() == Type.INT) {
                type = slots[first];
                data = slots[first + 2];
            } else {
                // an argument taken by itself: @Local(argsOnly = true, ordinal = 0) is the number, 1 the data
                for (int i = 0; i < args.length; i++) {
                    if (args[i].getSort() != Type.INT) continue;
                    int ordinal = argument(m, i);
                    if (ordinal == 0) type = slots[i];
                    else if (ordinal == 1) data = slots[i];
                }
            }
            if (type >= 0 && data >= 0) {
                LevelEvents1201Pass.toMod(m, type, data, false, era);
            } else if (type >= 0) {
                InsnList l = new InsnList();
                l.add(new VarInsnNode(Opcodes.ILOAD, type));
                l.add(LevelEvents1201Pass.flag(era));
                l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, LevelEvents1201Pass.HELPER, "modType", "(II)I", false));
                l.add(new VarInsnNode(Opcodes.ISTORE, type));
                m.instructions.insert(l);
                m.maxStack = Math.max(m.maxStack, 2);
            } else {
                if (data >= 0) notes.add("Mixin " + node.name + "." + m.name + ": sees the data of a level event as 1.21.1 sends it (it does not take the event's number)");
                continue;
            }
            for (int i = 0; wrap && i < args.length; i++) {
                if (!args[i].getDescriptor().equals(OPERATION)) continue;
                InsnList l = new InsnList();
                l.add(new VarInsnNode(Opcodes.ALOAD, slots[i]));
                l.add(LevelEvents1201Pass.flag(era));
                l.add(new MethodInsnNode(Opcodes.INVOKESTATIC, WRAPS, "levelEvent", "(" + OPERATION + "I)" + OPERATION, false));
                l.add(new VarInsnNode(Opcodes.ASTORE, slots[i]));
                m.instructions.insert(l);
                m.maxStack = Math.max(m.maxStack, 2);
            }
            notes.add("Mixin " + node.name + "." + m.name + ": level events have the numbers of the mod's version there");
            n++;
        }
        return n;
    }

    private static boolean hooks(MethodNode m, String injector) {
        for (List<AnnotationNode> list : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations))
            if (list != null) for (AnnotationNode a : list) if (a.desc.equals(injector) && HandlerArgs.selectorNames(a).contains("levelEvent")) return true;
        return false;
    }

    /** The ordinal of the target's argument parameter {@code i} is by its {@code @Local(argsOnly = true, ordinal = ...)}, else -1. */
    private static int argument(MethodNode m, int i) {
        List<AnnotationNode> all = new ArrayList<>();
        for (List<AnnotationNode>[] of : Arrays.asList(m.visibleParameterAnnotations, m.invisibleParameterAnnotations))
            if (of != null && i < of.length && of[i] != null) all.addAll(of[i]);
        for (AnnotationNode a : all) {
            if (!a.desc.equals(LOCAL) || a.values == null) continue;
            int only = a.values.indexOf("argsOnly"), ordinal = a.values.indexOf("ordinal");
            if (only >= 0 && Boolean.TRUE.equals(a.values.get(only + 1)) && ordinal >= 0) return (Integer) a.values.get(ordinal + 1);
        }
        return -1;
    }
}
