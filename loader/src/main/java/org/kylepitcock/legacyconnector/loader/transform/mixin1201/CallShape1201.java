package org.kylepitcock.legacyconnector.loader.transform.mixin1201;

import java.util.ArrayList;
import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A {@code @WrapOperation} or {@code @Redirect} of a call that 1.21.1 makes on another receiver with other operands ({@code W} rows of
 * {@code mixin-targets.tsv}): 1.19.2 drew GUI text with {@code font.drawShadow(poseStack, text, x, y, color)}, 1.21.1 with
 * {@code graphics.drawString(font, text, x, y, color)}. The handler gets a wrapper of the new call's shape that rebuilds the old operands and, for
 * {@code @WrapOperation}, an {@code Operation} taking the old operands that calls the new one; the injector annotation moves to the wrapper.
 *
 * <pre>
 * W  oldOwner  name  oldDesc  newOwner  newName  newDesc  operands  operation
 * </pre>
 * Both calls are instance calls: the operands are the receiver, then the arguments. {@code operands}: one token per old operand, an index into the new
 * operands or {@code Helper.method@N} (a static helper of the migrate package taking new operand N; {@code Helper.method@}: taking none, a value the
 * new call no longer takes, such as a fresh pose stack). {@code operation}: {@code Helper.method@N...}, a static helper taking the wrapper's
 * {@code Operation} and the new operands N (comma free, joined by '+') and answering an {@code Operation} of the old operands. A MixinExtras
 * {@code @WrapWithCondition} of a call returning nothing needs no operation: its wrapper answers what the handler answers (whether the call is made).
 * An operand index may also widen a new operand to {@code Object} where the old call took one. A {@code @Redirect} of an old call returning nothing
 * whose new call answers its receiver (a fluent {@code accept}) returns the receiver. A 10th column {@code in=name} limits the row to injectors into
 * methods of that name: the old call may still be made elsewhere ({@code Consumer.accept} is still {@code ServerEntity}'s broadcast). The 10th column
 * holds comma separated flags: {@code in=name}, and {@code static}: the new call is a static one, its operands are its arguments alone (1.21.1's
 * {@code Potion.getName(potion, prefix)} for 1.20.1's {@code potion.getName(prefix)}), and {@code ret=Helper.method}: the handler's value, of the old
 * call's meaning, is turned into the new call's ({@code (Object) -> Object}; 1.20.1's {@code Optional<Recipe>} of {@code getRecipeFor} is an
 * {@code Optional<RecipeHolder>} in 1.21.1, the same descriptor). A handler may also take arguments of the method it injects into after the operands
 * and the {@code Operation} (MixinExtras), or after the operands of a {@code @Redirect} (Mixin): the wrapper takes and passes them on.
 * <p>
 * A MixinExtras {@code @ModifyExpressionValue} of the old call needs no operands (column 8 may be {@code -}): the flags {@code val=Helper.method} (the new
 * call's value to the old one's meaning, {@code (newType) -> oldType}) and {@code back=Helper.method} (the handler's answer and the new call's value to
 * the value the method goes on with, {@code (oldType, newType) -> newType}) let it modify the new call's value: 1.20.1's Lure level of
 * {@code getFishingSpeedBonus(stack)} is 1.21.1's seconds of {@code getFishingTimeReduction(level, stack, entity)}.
 */
public final class CallShape1201 {
    private static final String HELPER_PACKAGE = "org/kylepitcock/legacyconnector/v1_20_1/migrate/";
    static final String WRAP_OPERATION = "Lcom/llamalad7/mixinextras/injector/wrapoperation/WrapOperation;";
    static final String REDIRECT = "Lorg/spongepowered/asm/mixin/injection/Redirect;";
    static final String OPERATION = "com/llamalad7/mixinextras/injector/wrapoperation/Operation";
    static final String MODIFY_EXPRESSION = "Lcom/llamalad7/mixinextras/injector/ModifyExpressionValue;";
    static final java.util.Set<String> WRAP_WITH_CONDITION = java.util.Set.of("Lcom/llamalad7/mixinextras/injector/WrapWithCondition;",
            "Lcom/llamalad7/mixinextras/injector/v2/WrapWithCondition;");

    private CallShape1201() {}

    /** One {@code W} row. */
    public record Row(String newOwner, String newName, String newDesc, List<String> operands, String operation, String scope, boolean newStatic, String ret,
            String val, String back) {
        public Row(String newOwner, String newName, String newDesc, List<String> operands, String operation, String scope) {
            this(newOwner, newName, newDesc, operands, operation, scope, false, null);
        }

        public Row(String newOwner, String newName, String newDesc, List<String> operands, String operation, String scope, boolean newStatic, String ret) {
            this(newOwner, newName, newDesc, operands, operation, scope, newStatic, ret, null, null);
        }

        public Row(String newOwner, String newName, String newDesc, List<String> operands, String operation, String scope, boolean newStatic) {
            this(newOwner, newName, newDesc, operands, operation, scope, newStatic, null);
        }

        /** The {@code @At} target string of the new call. */
        public String target() {
            return "L" + newOwner + ";" + newName + newDesc;
        }
    }

    /**
     * One {@code X} row: a {@code @Redirect} of an {@code instanceof} test ({@code (Object, Class) -> boolean}, found by the call it follows,
     * {@code @At(INVOKE, shift = AFTER)}) that 1.21.1 replaced with a call: 1.16's {@code Player.attack} swept when the held item was a
     * {@code SwordItem}, 1.21.1 when the stack can perform NeoForge's {@code SWORD_SWEEP}. The handler is called from a wrapper of the new call with
     * what the old test saw ({@code object}: {@code Helper.method@N} of new operand N) and the old class, and {@code combine} answers the new call's
     * value from the handler's answer and the new operands ({@code (Z, operands...) -> new return}).
     */
    public record InstanceofRow(String type, String newOwner, String newName, String newDesc, String object, String combine, String flags) {
        public String target() {
            return "L" + newOwner + ";" + newName + newDesc;
        }
    }

    /** Moves a redirected {@code instanceof}'s annotation of {@code handler} to a wrapper of the row's new call; true when done. */
    public static boolean wrapInstanceof(ClassNode node, MethodNode handler, AnnotationNode annotation, InstanceofRow row) {
        if (!REDIRECT.equals(annotation.desc)) return false;
        Type[] ha = Type.getArgumentTypes(handler.desc);
        if (ha.length != 2 || !ha[0].getDescriptor().equals("Ljava/lang/Object;") || !ha[1].getDescriptor().equals("Ljava/lang/Class;")
                || !Type.getReturnType(handler.desc).equals(Type.BOOLEAN_TYPE)) return false;
        List<Type> newOps = new ArrayList<>();
        newOps.add(Type.getObjectType(row.newOwner()));
        newOps.addAll(List.of(Type.getArgumentTypes(row.newDesc())));
        Type ret = Type.getReturnType(row.newDesc());
        boolean isStatic = (handler.access & Opcodes.ACC_STATIC) != 0;
        String desc = Type.getMethodDescriptor(ret, newOps.toArray(new Type[0]));
        String name = handler.name + "$mcc1201instanceof";
        for (MethodNode m : node.methods) if (m.name.equals(name)) return false;
        int[] slots = new int[newOps.size()];
        int slot = isStatic ? 0 : 1;
        for (int i = 0; i < newOps.size(); i++) {
            slots[i] = slot;
            slot += newOps.get(i).getSize();
        }
        int at = row.object().indexOf('@');
        if (at < 0) return false;
        int objectOperand = Integer.parseInt(row.object().substring(at + 1));
        MethodNode w = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC | (isStatic ? Opcodes.ACC_STATIC : 0), name, desc, null, null);
        if (!isStatic) w.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        w.instructions.add(new VarInsnNode(newOps.get(objectOperand).getOpcode(Opcodes.ILOAD), slots[objectOperand]));
        w.instructions.add(helper(row.object().substring(0, at), "(" + newOps.get(objectOperand).getDescriptor() + ")Ljava/lang/Object;"));
        w.instructions.add(new org.objectweb.asm.tree.LdcInsnNode(Type.getObjectType(row.type())));
        boolean itf = (node.access & Opcodes.ACC_INTERFACE) != 0;
        w.instructions.add(new MethodInsnNode(isStatic ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, node.name, handler.name, handler.desc, itf));
        StringBuilder cd = new StringBuilder("(Z");
        for (int i = 0; i < newOps.size(); i++) {
            w.instructions.add(new VarInsnNode(newOps.get(i).getOpcode(Opcodes.ILOAD), slots[i]));
            cd.append(newOps.get(i).getDescriptor());
        }
        w.instructions.add(helper(row.combine(), cd.append(')').append(ret.getDescriptor()).toString()));
        w.instructions.add(new InsnNode(ret.getOpcode(Opcodes.IRETURN)));
        w.maxLocals = slot;
        w.maxStack = slot + 4;
        for (List<AnnotationNode> l : java.util.Arrays.asList(handler.invisibleAnnotations, handler.visibleAnnotations)) if (l != null) l.remove(annotation);
        TargetRemap.retire(handler);
        setTarget(annotation, row.target());
        clearShift(annotation);
        if (w.visibleAnnotations == null) w.visibleAnnotations = new ArrayList<>();
        w.visibleAnnotations.add(annotation);
        node.methods.add(w);
        return true;
    }

    /** Drops the {@code shift} of the annotation's {@code @At}(s): the redirect aims at the new call itself. */
    @SuppressWarnings("unchecked")
    private static void clearShift(AnnotationNode injector) {
        if (injector.values == null) return;
        for (int i = 0; i + 1 < injector.values.size(); i += 2) {
            if (!"at".equals(injector.values.get(i))) continue;
            Object v = injector.values.get(i + 1);
            List<AnnotationNode> ats = v instanceof AnnotationNode a ? List.of(a) : v instanceof List<?> l ? (List<AnnotationNode>) l : List.of();
            for (AnnotationNode a : ats) {
                if (a.values == null) continue;
                for (int j = 0; j + 1 < a.values.size(); j += 2) {
                    if ("shift".equals(a.values.get(j))) {
                        a.values.remove(j + 1);
                        a.values.remove(j);
                        break;
                    }
                }
            }
        }
    }

    /**
     * Moves {@code annotation} of {@code handler} to a wrapper of the row's new call; true when done. The handler must take exactly the old operands
     * (and, for {@code @WrapOperation}, the {@code Operation} after them).
     */
    public static boolean wrap(ClassNode node, MethodNode handler, AnnotationNode annotation, String oldOwner, String oldDesc, Row row) {
        if (MODIFY_EXPRESSION.equals(annotation.desc)) return wrapExpression(node, handler, annotation, oldDesc, row);
        boolean wrapOp = WRAP_OPERATION.equals(annotation.desc);
        boolean condition = WRAP_WITH_CONDITION.contains(annotation.desc);
        if (!wrapOp && !condition && !REDIRECT.equals(annotation.desc)) return false;
        List<Type> oldOps = new ArrayList<>();
        oldOps.add(Type.getObjectType(oldOwner));
        oldOps.addAll(List.of(Type.getArgumentTypes(oldDesc)));
        List<Type> newOps = new ArrayList<>();
        if (!row.newStatic()) newOps.add(Type.getObjectType(row.newOwner()));
        newOps.addAll(List.of(Type.getArgumentTypes(row.newDesc())));
        Type[] ha = Type.getArgumentTypes(handler.desc);
        int expected = oldOps.size() + (wrapOp ? 1 : 0);
        if (ha.length < expected || row.operands().size() != oldOps.size()) return false;
        // arguments of the injected method the handler takes after the operands (MixinExtras, or a @Redirect's captured arguments): passed on unchanged
        List<Type> trailing = List.of(ha).subList(expected, ha.length);
        if (!trailing.isEmpty() && condition) return false;
        for (int i = 0; i < oldOps.size(); i++) if (!ha[i].equals(oldOps.get(i))) return false;
        if (wrapOp && !ha[oldOps.size()].getInternalName().equals(OPERATION)) return false;
        if (wrapOp && row.operation() == null) return false;
        // a void call 1.21.1 made fluent (it answers its receiver): a redirect's wrapper returns the receiver after the handler ran
        boolean fluent = REDIRECT.equals(annotation.desc) && Type.getReturnType(oldDesc).equals(Type.VOID_TYPE)
                && !row.newStatic() && Type.getReturnType(row.newDesc()).equals(newOps.get(0));
        if (!fluent && !Type.getReturnType(oldDesc).equals(Type.getReturnType(row.newDesc()))) return false;
        if (condition ? !Type.getReturnType(handler.desc).equals(Type.BOOLEAN_TYPE) || !Type.getReturnType(oldDesc).equals(Type.VOID_TYPE)
                : !Type.getReturnType(handler.desc).equals(Type.getReturnType(oldDesc))) return false;

        boolean isStatic = (handler.access & Opcodes.ACC_STATIC) != 0;
        List<Type> wrapperArgs = new ArrayList<>(newOps);
        if (wrapOp) wrapperArgs.add(Type.getObjectType(OPERATION));
        wrapperArgs.addAll(trailing);
        String desc = Type.getMethodDescriptor(fluent ? newOps.get(0) : Type.getReturnType(handler.desc), wrapperArgs.toArray(new Type[0]));
        String name = handler.name + "$mcc1201call";
        for (MethodNode m : node.methods) if (m.name.equals(name)) return false;
        int[] slots = new int[wrapperArgs.size()];
        int slot = isStatic ? 0 : 1;
        for (int i = 0; i < wrapperArgs.size(); i++) {
            slots[i] = slot;
            slot += wrapperArgs.get(i).getSize();
        }
        MethodNode w = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC | (isStatic ? Opcodes.ACC_STATIC : 0), name, desc, null, null);
        if (!isStatic) w.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        for (int p = 0; p < oldOps.size(); p++) {
            String tok = row.operands().get(p).trim();
            int at = tok.indexOf('@');
            if (at < 0) {
                int i = Integer.parseInt(tok);
                Type t = newOps.get(i);
                boolean widened = oldOps.get(p).getDescriptor().equals("Ljava/lang/Object;") && (t.getSort() == Type.OBJECT || t.getSort() == Type.ARRAY);
                if (!t.equals(oldOps.get(p)) && !widened) return false;
                w.instructions.add(new VarInsnNode(t.getOpcode(Opcodes.ILOAD), slots[i]));
                continue;
            }
            if (at == tok.length() - 1) {
                w.instructions.add(helper(tok.substring(0, at), "()" + oldOps.get(p).getDescriptor()));
                continue;
            }
            int i = Integer.parseInt(tok.substring(at + 1));
            w.instructions.add(new VarInsnNode(newOps.get(i).getOpcode(Opcodes.ILOAD), slots[i]));
            w.instructions.add(helper(tok.substring(0, at), "(" + newOps.get(i).getDescriptor() + ")" + oldOps.get(p).getDescriptor()));
        }
        if (wrapOp) {
            String tok = row.operation().trim();
            int at = tok.indexOf('@');
            StringBuilder hd = new StringBuilder("(L" + OPERATION + ";");
            w.instructions.add(new VarInsnNode(Opcodes.ALOAD, slots[newOps.size()]));
            if (at >= 0 && at + 1 < tok.length()) for (String n : tok.substring(at + 1).split("\\+")) {
                int i = Integer.parseInt(n.trim());
                w.instructions.add(new VarInsnNode(newOps.get(i).getOpcode(Opcodes.ILOAD), slots[i]));
                hd.append(newOps.get(i).getDescriptor());
            }
            hd.append(")L").append(OPERATION).append(';');
            w.instructions.add(helper(at < 0 ? tok : tok.substring(0, at), hd.toString()));
            for (int i = 0; i < trailing.size(); i++) w.instructions.add(new VarInsnNode(trailing.get(i).getOpcode(Opcodes.ILOAD), slots[newOps.size() + 1 + i]));
        } else {
            for (int i = 0; i < trailing.size(); i++) w.instructions.add(new VarInsnNode(trailing.get(i).getOpcode(Opcodes.ILOAD), slots[newOps.size() + i]));
        }
        boolean itf = (node.access & Opcodes.ACC_INTERFACE) != 0;
        w.instructions.add(new MethodInsnNode(isStatic ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, node.name, handler.name, handler.desc, itf));
        if (fluent) w.instructions.add(new VarInsnNode(Opcodes.ALOAD, slots[0]));
        else if (row.ret() != null && Type.getReturnType(desc).getSort() >= Type.ARRAY) {
            w.instructions.add(helper(row.ret(), "(Ljava/lang/Object;)Ljava/lang/Object;"));
            w.instructions.add(new org.objectweb.asm.tree.TypeInsnNode(Opcodes.CHECKCAST, Type.getReturnType(desc).getInternalName()));
        }
        w.instructions.add(new InsnNode(Type.getReturnType(desc).getOpcode(Opcodes.IRETURN)));
        w.maxLocals = slot;
        w.maxStack = slot + 4;
        // the annotation moves to the wrapper, aimed at the new call
        for (List<AnnotationNode> l : java.util.Arrays.asList(handler.invisibleAnnotations, handler.visibleAnnotations)) if (l != null) l.remove(annotation);
        TargetRemap.retire(handler);
        setTarget(annotation, row.target());
        if (w.visibleAnnotations == null) w.visibleAnnotations = new ArrayList<>();
        w.visibleAnnotations.add(annotation);
        node.methods.add(w);
        return true;
    }

    /**
     * A {@code @ModifyExpressionValue} of the old call: a wrapper taking the new call's value (and the handler's trailing arguments of the injected
     * method) converts it to the old meaning ({@code val}), asks the handler, and converts its answer back with the new value ({@code back}).
     */
    private static boolean wrapExpression(ClassNode node, MethodNode handler, AnnotationNode annotation, String oldDesc, Row row) {
        if (row.val() == null || row.back() == null) return false;
        Type oldRet = Type.getReturnType(oldDesc);
        Type newRet = Type.getReturnType(row.newDesc());
        if (oldRet.getSort() == Type.VOID || newRet.getSort() == Type.VOID) return false;
        Type[] ha = Type.getArgumentTypes(handler.desc);
        if (ha.length < 1 || !ha[0].equals(oldRet) || !Type.getReturnType(handler.desc).equals(oldRet)) return false;
        List<Type> trailing = List.of(ha).subList(1, ha.length);
        boolean isStatic = (handler.access & Opcodes.ACC_STATIC) != 0;
        List<Type> wrapperArgs = new ArrayList<>();
        wrapperArgs.add(newRet);
        wrapperArgs.addAll(trailing);
        String desc = Type.getMethodDescriptor(newRet, wrapperArgs.toArray(new Type[0]));
        String name = handler.name + "$mcc1201call";
        for (MethodNode m : node.methods) if (m.name.equals(name)) return false;
        int[] slots = new int[wrapperArgs.size()];
        int slot = isStatic ? 0 : 1;
        for (int i = 0; i < wrapperArgs.size(); i++) {
            slots[i] = slot;
            slot += wrapperArgs.get(i).getSize();
        }
        MethodNode w = new MethodNode(Opcodes.ACC_PRIVATE | Opcodes.ACC_SYNTHETIC | (isStatic ? Opcodes.ACC_STATIC : 0), name, desc, null, null);
        if (!isStatic) w.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        w.instructions.add(new VarInsnNode(newRet.getOpcode(Opcodes.ILOAD), slots[0]));
        w.instructions.add(helper(row.val(), "(" + newRet.getDescriptor() + ")" + oldRet.getDescriptor()));
        for (int i = 0; i < trailing.size(); i++) w.instructions.add(new VarInsnNode(trailing.get(i).getOpcode(Opcodes.ILOAD), slots[1 + i]));
        boolean itf = (node.access & Opcodes.ACC_INTERFACE) != 0;
        w.instructions.add(new MethodInsnNode(isStatic ? Opcodes.INVOKESTATIC : Opcodes.INVOKESPECIAL, node.name, handler.name, handler.desc, itf));
        w.instructions.add(new VarInsnNode(newRet.getOpcode(Opcodes.ILOAD), slots[0]));
        w.instructions.add(helper(row.back(), "(" + oldRet.getDescriptor() + newRet.getDescriptor() + ")" + newRet.getDescriptor()));
        w.instructions.add(new InsnNode(newRet.getOpcode(Opcodes.IRETURN)));
        w.maxLocals = slot;
        w.maxStack = slot + 4;
        for (List<AnnotationNode> l : java.util.Arrays.asList(handler.invisibleAnnotations, handler.visibleAnnotations)) if (l != null) l.remove(annotation);
        TargetRemap.retire(handler);
        setTarget(annotation, row.target());
        if (w.visibleAnnotations == null) w.visibleAnnotations = new ArrayList<>();
        w.visibleAnnotations.add(annotation);
        node.methods.add(w);
        return true;
    }

    private static MethodInsnNode helper(String token, String desc) {
        int dot = token.lastIndexOf('.');
        String cls = token.substring(0, dot);
        if (!cls.contains("/")) cls = HELPER_PACKAGE + cls;
        return new MethodInsnNode(Opcodes.INVOKESTATIC, cls, token.substring(dot + 1), desc, false);
    }

    /** Sets {@code target} of the annotation's {@code @At}(s). */
    @SuppressWarnings("unchecked")
    private static void setTarget(AnnotationNode injector, String target) {
        if (injector.values == null) return;
        for (int i = 0; i + 1 < injector.values.size(); i += 2) {
            if (!"at".equals(injector.values.get(i))) continue;
            Object v = injector.values.get(i + 1);
            List<AnnotationNode> ats = v instanceof AnnotationNode a ? List.of(a) : v instanceof List<?> l ? (List<AnnotationNode>) l : List.of();
            for (AnnotationNode at : ats) {
                if (at.values == null) continue;
                for (int j = 0; j + 1 < at.values.size(); j += 2) if ("target".equals(at.values.get(j))) at.values.set(j + 1, target);
            }
        }
    }
}
