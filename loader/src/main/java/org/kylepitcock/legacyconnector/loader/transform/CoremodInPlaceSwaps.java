package org.kylepitcock.legacyconnector.loader.transform;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import org.kylepitcock.legacyconnector.loader.LegacyVersion;
import org.kylepitcock.legacyconnector.loader.mapping.McpMappings;
import org.kylepitcock.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * In-place swaps: a legacy coremod transformer that REPLACES a method of a Minecraft class (Player API turns {@code EntityPlayerSP.onUpdate()} into
 * {@code ClientPlayerAPI.onUpdate(this)} and keeps the original body as an added {@code localOnUpdate()}), applied to the shim class that models it, the way
 * a modern mod would: in the coremod mixin {@link CoremodAdditionMixins} generates for the change (legacy names, translated with the jar that owns it).
 *
 * <ul>
 * <li>The replaced method gets a HEAD injection that runs the transformer's new body (copied into the mixin as {@code mcc$api$<name>}) and returns its
 * result, so every caller of the shim method, the game's swap slots included, reaches the coremod's dispatch.</li>
 * <li>The added method that carries the original body (instruction for instruction) runs the shim's own method instead of the vanilla body: it arms a
 * one-shot guard ({@code CoremodSwapGuard}) and calls the method, whose injection consumes the guard and lets the shim's body run.</li>
 * </ul>
 * A change counts as a replacement when the original body moved into an added method, or when the new body keeps none of the old body's calls and field
 * accesses; an insertion into a body that stays is a hook ({@link CoremodHookDiscovery}, replayed at the run time's places), never a swap.
 *
 * <p>Fail closed: a replaced method the shim class does not declare itself, or one whose moved original no other method carries, is left as it is and named
 * once per class in the log. Sites taken by a swap are dropped from the hook list ({@link #dropSwapped}), so a dispatch never runs twice.
 */
public final class CoremodInPlaceSwaps {
    /** The run time's one-shot guard between a moved original and the injection of its method. */
    static final String GUARD = "org/kylepitcock/legacyconnector/v1_7_10/bridge/CoremodSwapGuard";
    static final String API_PREFIX = "mcc$api$";
    static final String HANDLER_PREFIX = "mcc$swap$";
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;";
    private static final String AT = "Lorg/spongepowered/asm/mixin/injection/At;";
    private static final String CI = "org/spongepowered/asm/mixin/injection/callback/CallbackInfo";
    private static final String CIR = "org/spongepowered/asm/mixin/injection/callback/CallbackInfoReturnable";
    private static volatile ShimIndex shim;

    private CoremodInPlaceSwaps() {}

    /** One replaced method ({@code name+desc}, SRG) and the added method that carries its original body ({@code name+desc}, or null). */
    public record Swap(String method, String moved) {
        String name() {
            return method.substring(0, method.indexOf('('));
        }

        String desc() {
            return method.substring(method.indexOf('('));
        }
    }

    /** The shim index of this start, for the hook scan's filter ({@link #dropSwapped}); set by the locator before any coremod runs. */
    public static void useShim(ShimIndex index) {
        shim = index;
    }

    /**
     * The swaps of one change. {@code shimDeclares}: the shim class declares a method of that (SRG) name; {@code leftAlone} collects the replaced
     * methods that are not swapped, with the reason.
     */
    public static List<Swap> find(ClassNode before, ClassNode after, Predicate<String> shimDeclares, List<String> leftAlone) {
        Map<String, MethodNode> old = new HashMap<>();
        for (MethodNode m : before.methods) old.put(m.name + m.desc, m);
        Set<String> movedTaken = new HashSet<>();
        List<Swap> out = new ArrayList<>();
        for (MethodNode m : after.methods) {
            if (m.name.startsWith("<") || (m.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT)) != 0) continue;
            MethodNode was = old.get(m.name + m.desc);
            if (was == null || (was.access & (Opcodes.ACC_STATIC | Opcodes.ACC_ABSTRACT)) != 0) continue;
            List<String> wasText = CoremodHookDiscovery.text(was);
            List<String> nowText = CoremodHookDiscovery.text(m);
            if (wasText.equals(nowText)) continue;
            String moved = null;
            for (MethodNode a : after.methods) {
                String key = a.name + a.desc;
                if (old.containsKey(key) || a.name.startsWith("<") || (a.access & Opcodes.ACC_STATIC) != 0 || movedTaken.contains(key)) continue;
                if (a.desc.equals(m.desc) && CoremodHookDiscovery.text(a).equals(wasText)) {
                    moved = key;
                    break;
                }
            }
            if (moved == null && !keepsNothing(wasText, nowText)) continue; // an insertion: a hook
            if (!shimDeclares.test(m.name)) {
                leftAlone.add(m.name + m.desc + " (the shim class does not declare it)");
                continue;
            }
            if (moved != null) movedTaken.add(moved);
            out.add(new Swap(m.name + m.desc, moved));
        }
        return out;
    }

    /** The new body keeps none of the old body's calls and field accesses: the method was replaced, not hooked. */
    private static boolean keepsNothing(List<String> was, List<String> now) {
        Set<String> kept = new HashSet<>(now);
        for (String line : was) if (references(line) && kept.contains(line)) return false;
        return true;
    }

    private static boolean references(String line) {
        return line.startsWith("invoke") || line.startsWith("getfield") || line.startsWith("putfield") || line.startsWith("getstatic") || line.startsWith("putstatic");
    }

    /**
     * Adds a swap to {@code mixin}: the transformer's body as {@code mcc$api$<name>} and the HEAD injection that runs it. {@code target}: the injection
     * selector of the method as the translated shim class has it ({@code name(desc)}; mixin strings are not renamed by the translation).
     */
    static void apply(ClassNode mixin, ClassNode after, Swap swap, String target) {
        MethodNode body = null;
        for (MethodNode m : after.methods) if ((m.name + m.desc).equals(swap.method())) body = m;
        if (body == null) return;
        String name = swap.name();
        String desc = swap.desc();
        MethodNode api = new MethodNode(Opcodes.ACC_PUBLIC, API_PREFIX + name, desc, body.signature,
                body.exceptions == null ? null : body.exceptions.toArray(new String[0]));
        body.accept(api);
        api.access = Opcodes.ACC_PUBLIC;
        api.maxStack += 2;
        mixin.methods.add(api);

        Type ret = Type.getReturnType(desc);
        Type[] args = Type.getArgumentTypes(desc);
        boolean isVoid = ret.getSort() == Type.VOID;
        StringBuilder handlerDesc = new StringBuilder("(");
        for (Type a : args) handlerDesc.append(a.getDescriptor());
        handlerDesc.append('L').append(isVoid ? CI : CIR).append(";)V");
        MethodNode h = new MethodNode(Opcodes.ACC_PRIVATE, HANDLER_PREFIX + name, handlerDesc.toString(), null, null);
        int ciSlot = 1;
        for (Type a : args) ciSlot += a.getSize();
        // a call from the moved original: the shim's own body runs
        h.visitVarInsn(Opcodes.ALOAD, 0);
        h.visitLdcInsn(swap.method());
        h.visitMethodInsn(Opcodes.INVOKESTATIC, GUARD, "consume", "(Ljava/lang/Object;Ljava/lang/String;)Z", false);
        Label dispatch = new Label();
        h.visitJumpInsn(Opcodes.IFEQ, dispatch);
        h.visitInsn(Opcodes.RETURN);
        h.visitLabel(dispatch);
        if (!isVoid) h.visitVarInsn(Opcodes.ALOAD, ciSlot);
        h.visitVarInsn(Opcodes.ALOAD, 0);
        int slot = 1;
        for (Type a : args) {
            h.visitVarInsn(a.getOpcode(Opcodes.ILOAD), slot);
            slot += a.getSize();
        }
        h.visitMethodInsn(Opcodes.INVOKEVIRTUAL, mixin.name, API_PREFIX + name, desc, false);
        if (isVoid) {
            h.visitVarInsn(Opcodes.ALOAD, ciSlot);
            h.visitMethodInsn(Opcodes.INVOKEVIRTUAL, CI, "cancel", "()V", false);
        } else {
            box(h, ret);
            h.visitMethodInsn(Opcodes.INVOKEVIRTUAL, CIR, "setReturnValue", "(Ljava/lang/Object;)V", false);
        }
        h.visitInsn(Opcodes.RETURN);
        h.visitMaxs(slot + 4, ciSlot + 1);
        AnnotationNode at = new AnnotationNode(AT);
        at.values = new ArrayList<>(List.of("value", "HEAD"));
        AnnotationNode inject = new AnnotationNode(INJECT);
        inject.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of(target)), "at", new ArrayList<>(List.of(at)),
                "cancellable", Boolean.TRUE, "remap", Boolean.FALSE, "require", 0));
        h.visibleAnnotations = new ArrayList<>(List.of(inject));
        mixin.methods.add(h);
    }

    /** The moved original as the mixin carries it: arm the guard, call the (shim) method, disarm. {@code owner}: the Minecraft class (legacy name). */
    static MethodNode movedOriginal(MethodNode added, String owner, Swap swap) {
        MethodNode m = new MethodNode((added.access & ~(Opcodes.ACC_FINAL | Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED | Opcodes.ACC_ABSTRACT)) | Opcodes.ACC_PUBLIC,
                added.name, added.desc, added.signature, added.exceptions == null ? null : added.exceptions.toArray(new String[0]));
        Type ret = Type.getReturnType(added.desc);
        Type[] args = Type.getArgumentTypes(added.desc);
        Label start = new Label(), end = new Label(), handler = new Label();
        m.visitTryCatchBlock(start, end, handler, null);
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitLdcInsn(swap.method());
        m.visitMethodInsn(Opcodes.INVOKESTATIC, GUARD, "arm", "(Ljava/lang/Object;Ljava/lang/String;)V", false);
        m.visitLabel(start);
        m.visitVarInsn(Opcodes.ALOAD, 0);
        int slot = 1;
        for (Type a : args) {
            m.visitVarInsn(a.getOpcode(Opcodes.ILOAD), slot);
            slot += a.getSize();
        }
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, owner, swap.name(), swap.desc(), false);
        m.visitLabel(end);
        m.visitMethodInsn(Opcodes.INVOKESTATIC, GUARD, "disarm", "()V", false);
        m.visitInsn(ret.getOpcode(Opcodes.IRETURN));
        m.visitLabel(handler);
        m.visitMethodInsn(Opcodes.INVOKESTATIC, GUARD, "disarm", "()V", false);
        m.visitInsn(Opcodes.ATHROW);
        m.visitMaxs(slot + 2, slot);
        return m;
    }

    private static void box(MethodNode h, Type t) {
        String owner = switch (t.getSort()) {
            case Type.BOOLEAN -> "java/lang/Boolean";
            case Type.BYTE -> "java/lang/Byte";
            case Type.CHAR -> "java/lang/Character";
            case Type.SHORT -> "java/lang/Short";
            case Type.INT -> "java/lang/Integer";
            case Type.LONG -> "java/lang/Long";
            case Type.FLOAT -> "java/lang/Float";
            case Type.DOUBLE -> "java/lang/Double";
            default -> null;
        };
        if (owner != null) h.visitMethodInsn(Opcodes.INVOKESTATIC, owner, "valueOf", "(" + t.getDescriptor() + ")L" + owner + ";", false);
    }

    /** The injection selector of a method in the translated shim class: the readable name and the descriptor in shim names. */
    static Function<String, String> selector(LegacyVersion version, ShimIndex index) {
        McpMappings mappings = McpMappings.forVersion(version);
        return method -> {
            String name = method.substring(0, method.indexOf('('));
            String mapped = mappings.method(name);
            String desc = method.substring(name.length());
            Type type = Type.getMethodType(desc);
            StringBuilder out = new StringBuilder(mapped != null ? mapped : name).append('(');
            for (Type a : type.getArgumentTypes()) out.append(shimType(a, version, index));
            return out.append(')').append(shimType(type.getReturnType(), version, index)).toString();
        };
    }

    private static String shimType(Type t, LegacyVersion version, ShimIndex index) {
        if (t.getSort() == Type.ARRAY) return "[".repeat(t.getDimensions()) + shimType(t.getElementType(), version, index);
        if (t.getSort() != Type.OBJECT) return t.getDescriptor();
        String n = t.getInternalName();
        if (index != null && index.contains(version.shimPrefix() + n)) return "L" + version.shimPrefix() + n + ";";
        if (n.startsWith("net/minecraft/")) return "L" + version.linkPrefix() + n + ";";
        return t.getDescriptor();
    }

    /** The shim class declares a method of that SRG name (its readable name), given the shim index. */
    static Predicate<String> declares(ShimIndex index, LegacyVersion version, String className) {
        if (index == null) return n -> false;
        var info = index.get(version.shimPrefix() + className);
        if (info == null) return n -> false;
        McpMappings mappings = McpMappings.forVersion(version);
        return n -> {
            String mapped = mappings.method(n);
            String prefix = (mapped != null ? mapped : n) + "(";
            for (String key : info.methods.keySet()) if (key.startsWith(prefix)) return true;
            return false;
        };
    }

    /** The hooks of {@code hooks} whose site is a method a swap takes (the swap's dispatch replaces them); the rest is returned unchanged. */
    static List<CoremodHookDiscovery.Hook> dropSwapped(List<CoremodHookDiscovery.Hook> hooks, List<CoremodHookScan.Change> changes, String mc) {
        ShimIndex index = shim;
        LegacyVersion version = null;
        for (LegacyVersion v : LegacyVersion.values()) if (v.id().equals(mc)) version = v;
        if (index == null || version == null || hooks.isEmpty()) return hooks;
        Set<String> sites = new HashSet<>();
        for (CoremodHookScan.Change c : changes) {
            try {
                for (Swap s : find(c.before(), c.after(), declares(index, version, c.before().name), new ArrayList<>())) {
                    sites.add(c.before().name + "." + s.method() + "#");
                }
            } catch (RuntimeException e) {
                // an unreadable change keeps its hooks
            }
        }
        if (sites.isEmpty()) return hooks;
        List<CoremodHookDiscovery.Hook> out = new ArrayList<>();
        for (CoremodHookDiscovery.Hook h : hooks) {
            boolean taken = false;
            for (String s : sites) if (h.site().startsWith(s)) taken = true;
            if (!taken) out.add(h);
        }
        return out;
    }
}
