package org.kylebeep.legacyconnector.loader.transform;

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
 * captured locals, several targets and sugar stay as they are; what a {@code @WrapMethod} hands on becomes the game's again. A {@code @Local} that takes the
 * number or the data counts by its ordinal or index; one this cannot place (a {@code LocalIntRef}, which writes through to the game's variable, a local by
 * name, or one of a handler that also hooks other methods) keeps the game's value, and the report says so. The handlers of other injectors see the numbers
 * as they are sent, unless they make the event themselves ({@link LevelEvents1201Pass}).
 */
final class LevelEventHooks1201 {
    private static final Set<String> TARGETS = Set.of(LevelEvents1201Pass.RENDERER, "net/minecraft/server/level/ServerLevel", "net/minecraft/client/multiplayer/ClientLevel");
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;", WRAP = "Lcom/llamalad7/mixinextras/injector/wrapmethod/WrapMethod;";
    private static final String LOCAL = "Lcom/llamalad7/mixinextras/sugar/Local;", OPERATION = "Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;";
    private static final String INT_REF = "Lcom/llamalad7/mixinextras/sugar/ref/LocalIntRef;";
    private static final String WRAPS = "org/kylebeep/legacyconnector/v1_20_1/migrate/MethodWraps1201";

    private LevelEventHooks1201() {}

    /** After the selectors are 1.21.1's. Answers how many handlers changed. */
    static int apply(ClassNode node, int era, List<String> notes) {
        AnnotationNode mixin = Mixin1201.find(node.invisibleAnnotations, Mixin1201.MIXIN);
        if (mixin == null) mixin = Mixin1201.find(node.visibleAnnotations, Mixin1201.MIXIN);
        List<String> into = mixin == null ? List.of() : Mixin1201.targets(mixin);
        if (into.stream().noneMatch(TARGETS::contains)) return 0;
        // the variable of the event's number: the levels' method has the player before it, the renderer's has not; unknown for a mixin into both
        int number = into.stream().noneMatch(LevelEvents1201Pass.RENDERER::equals) ? 2 : into.size() == 1 ? 1 : -1;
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
                // an argument taken by itself: @Local(ordinal = 0), or the index of its variable, is the number, ordinal 1 the data
                boolean alone = onlyLevelEvent(m, wrap ? WRAP : INJECT), raw = false;
                for (int i = 0; i < args.length; i++) {
                    AnnotationNode local = local(m, i);
                    if (local == null || args[i].getSort() != Type.INT && !args[i].getDescriptor().equals(INT_REF)) continue;
                    int argument = args[i].getSort() == Type.INT && alone ? argument(local, number) : -1;
                    if (argument == 0) type = slots[i];
                    else if (argument == 1) data = slots[i];
                    else if (argument < 0) raw = true;
                }
                if (raw) notes.add("Mixin " + node.name + "." + m.name + ": a local number it takes from levelEvent keeps 1.21.1's value where it is the event's number or data");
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

    /** The injector's selectors name no other method, whose own numbers a translation would change. */
    private static boolean onlyLevelEvent(MethodNode m, String injector) {
        for (List<AnnotationNode> list : Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations))
            if (list != null) for (AnnotationNode a : list) if (a.desc.equals(injector) && !HandlerArgs.selectorNames(a).stream().allMatch("levelEvent"::equals)) return false;
        return true;
    }

    private static AnnotationNode local(MethodNode m, int i) {
        for (List<AnnotationNode>[] of : Arrays.asList(m.visibleParameterAnnotations, m.invisibleParameterAnnotations))
            if (of != null && i < of.length && of[i] != null) for (AnnotationNode a : of[i]) if (a.desc.equals(LOCAL)) return a;
        return null;
    }

    /**
     * What an int {@code @Local} of {@code levelEvent} is: 0 the event's number, 1 its data (the method's first two ints, whether only arguments count or
     * all variables), 2 a variable of the body, -1 not known. {@code number}: the variable of the number, -1 when not known.
     */
    private static int argument(AnnotationNode a, int number) {
        for (int i = 0; a.values != null && i + 1 < a.values.size(); i += 2) {
            if (!(a.values.get(i + 1) instanceof Integer v) || v < 0) continue;
            if ("ordinal".equals(a.values.get(i))) return Math.min(v, 2);
            if ("index".equals(a.values.get(i))) return number < 0 ? -1 : v == number ? 0 : v == number + 2 ? 1 : 2;
        }
        return -1;
    }
}
