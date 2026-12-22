package org.kylepitcock.legacyconnector.loader.transform;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.kylepitcock.legacyconnector.loader.transform.mixin1201.InjectionRepair;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Mixins into a class of an installed native library (Sodium, Create...), judged against that library's jar. The target proof of {@link InjectionRepair} only
 * knows Minecraft and NeoForge. A handler that no longer fits its method makes Mixin fail in the middle of the class: what was merged before stays, the
 * class does not verify and the game stops. Such a mixin is found here, before the game sees it:
 * <ul>
 *   <li>a mixin class with a hook, shadow or overwrite the library's class cannot take is given up as a whole ({@link #misfit});</li>
 *   <li>an accessor interface stays (the mod casts to it), without the methods whose member is gone ({@link #trimAccessors});</li>
 *   <li>a hook of a method the library no longer has by any shape finds nothing and does no harm: it is only reported ({@link #gone}).</li>
 * </ul>
 * What the jar does not say (an unknown class, a selector form not understood) is never held against a mixin.
 */
final class LibraryMixinFit1201 {
    private LibraryMixinFit1201() {}

    static final String INSTALLED = " in the installed 1.21.1 build of the library";
    private static final String MIXIN = "Lorg/spongepowered/asm/mixin/";
    private static final String EXTRAS = "Lcom/llamalad7/mixinextras/";
    private static final String INJECT = MIXIN + "injection/Inject;";
    private static final String OPERATION = EXTRAS + "injector/wrapoperation/Operation;";
    private static final String WRAP_METHOD = EXTRAS + "injector/wrapmethod/WrapMethod;";
    private static final String MODIFY_RETURN = EXTRAS + "injector/ModifyReturnValue;";
    private static final String CALLBACK = MIXIN + "injection/callback/CallbackInfo;";
    private static final String CALLBACK_RETURNABLE = MIXIN + "injection/callback/CallbackInfoReturnable;";
    /** Injectors whose handler takes one value of its own, then (optionally) the target method's first parameters. */
    private static final Set<String> VALUE_THEN_TARGET = Set.of(MIXIN + "injection/ModifyVariable;", MIXIN + "injection/ModifyConstant;", MIXIN + "injection/ModifyArgs;",
            MODIFY_RETURN, EXTRAS + "injector/ModifyExpressionValue;");
    private static final Pattern SELECTOR = Pattern.compile("^(?:L([^;]+);)?([A-Za-z0-9_$<>]+)(\\(.*)?$");

    /** Why the mixin class cannot go into its library targets as it stands ({@code target.member: reason}), or null when nothing speaks against it. */
    static String misfit(ClassNode node, List<String> targets) {
        if ((node.access & Opcodes.ACC_INTERFACE) != 0) return null;
        for (String target : targets) {
            NativeClasses1201.Info info = info(target);
            if (info == null) continue;
            if (info.isInterface()) return target + " is an interface" + INSTALLED;
            for (MethodNode m : node.methods) {
                for (AnnotationNode a : annotations(m)) {
                    String why = InjectionRepair.isInjector(a.desc) ? hook(m, a, target, info) : member(m, a, info);
                    if (why != null) return target + "." + why;
                }
            }
            for (FieldNode f : node.fields) {
                for (AnnotationNode a : annotations(f.invisibleAnnotations, f.visibleAnnotations)) {
                    if (!a.desc.equals(MIXIN + "Shadow;") || value(a, "aliases") != null) continue;
                    if (!info.fields().contains(f.name + ":" + f.desc) && supersKnown(info)) return target + "." + f.name + ": the @Shadow field is not" + INSTALLED;
                }
            }
        }
        return null;
    }

    /** The hooks whose method the library no longer has by name ({@code target.method TAB injector}): Mixin finds nothing for them, that part does nothing. */
    static List<String> gone(ClassNode node, List<String> targets) {
        List<String> out = new ArrayList<>();
        for (String target : targets) {
            NativeClasses1201.Info info = info(target);
            if (info == null) continue;
            for (MethodNode m : node.methods) {
                for (AnnotationNode a : annotations(m)) {
                    if (!InjectionRepair.isInjector(a.desc)) continue;
                    List<Matcher> selectors = selectors(a);
                    if (selectors.isEmpty()) continue;
                    if (selectors.stream().allMatch(s -> (s.group(1) == null || s.group(1).equals(target)) && named(info, s.group(2)).isEmpty())) {
                        out.add(target + "." + selectors.get(0).group(2) + "\t" + a.desc.substring(a.desc.lastIndexOf('/') + 1));
                    }
                }
            }
        }
        return out;
    }

    /** Removes the {@code @Accessor}s and {@code @Invoker}s of an interface whose member the library's class lacks; the removed ones as {@code target.member}. */
    static List<String> trimAccessors(ClassNode node, List<String> targets) {
        List<String> out = new ArrayList<>();
        if ((node.access & Opcodes.ACC_INTERFACE) == 0) return out;
        for (String target : targets) {
            NativeClasses1201.Info info = info(target);
            if (info == null) continue;
            node.methods.removeIf(m -> {
                for (AnnotationNode a : annotations(m)) {
                    String missing = accessor(m, a, info);
                    if (missing == null) continue;
                    out.add(target + "." + missing);
                    return true;
                }
                return false;
            });
        }
        return out;
    }

    /**
     * The target of a mixin that names a class the installed library's 1.21.1 build does not have, when that library is recognised by the classes that moved
     * with it ({@code lib-classes.tsv}: Sodium's old package has rows, this class has none). Mixin skips such a mixin; null when the target may be there.
     */
    static String goneClass(List<String> targets, Mc1201Hierarchy h) {
        for (String target : targets) {
            String pkg = NativeClasses1201.packagePrefix(target, 4);
            String sibling = pkg == null ? null : MOVED.get(pkg);
            if (sibling == null || Mc1201Tables.ofFallbackLibrary(target) || h.knows(target)) return null;
            if (Boolean.TRUE.equals(NativeClasses1201.presence(target)) || !Boolean.TRUE.equals(NativeClasses1201.presence(sibling))) return null;
        }
        return targets.isEmpty() ? null : targets.get(0);
    }

    /** First four package segments of a library's old classes to one of its 1.21.1 classes. */
    private static final Map<String, String> MOVED = moved();

    private static Map<String, String> moved() {
        Map<String, String> out = new HashMap<>();
        try (InputStream in = LibraryMixinFit1201.class.getClassLoader().getResourceAsStream("legacyconnector/forward/1.20.1/lib-classes.tsv")) {
            if (in == null) return out;
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
            for (String line; (line = r.readLine()) != null; ) {
                String[] f = line.split("\t", -1);
                if (line.startsWith("#") || f.length < 2 || f[1].startsWith("org/kylepitcock/")) continue;
                String from = NativeClasses1201.packagePrefix(f[0], 4), to = NativeClasses1201.packagePrefix(f[1], 4);
                if (from != null && !from.equals(to)) out.putIfAbsent(from, f[1].trim());
            }
        } catch (IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
        return Map.copyOf(out);
    }

    /** The library's class; null for Minecraft and NeoForge (proven elsewhere) and for a class no native jar holds. */
    private static NativeClasses1201.Info info(String target) {
        if (target.startsWith("net/minecraft/") || target.startsWith("com/mojang/") || target.startsWith("net/neoforged/")) return null;
        return NativeClasses1201.declared(target);
    }

    private static String hook(MethodNode handler, AnnotationNode a, String target, NativeClasses1201.Info info) {
        for (Matcher s : selectors(a)) {
            if (s.group(1) != null && !s.group(1).equals(target)) continue;
            List<String> overloads = named(info, s.group(2));
            if (overloads.isEmpty()) continue;
            String desc = s.group(3);
            List<String> chosen = desc == null ? overloads : overloads.stream().filter(desc::equals).toList();
            if (chosen.isEmpty()) {
                if (otherSelectorMatches(a, target, info)) continue; // one selector per version of the library
                return s.group(2) + desc + ": the method has another shape" + INSTALLED;
            }
            if (chosen.stream().noneMatch(d -> fits(handler, a.desc, s.group(2), d, info.statics().contains(s.group(2) + d)))) {
                return s.group(2) + ": the hook " + handler.name + " does not fit the method" + INSTALLED;
            }
        }
        return null;
    }

    private static boolean otherSelectorMatches(AnnotationNode a, String target, NativeClasses1201.Info info) {
        return selectors(a).stream().anyMatch(s -> (s.group(1) == null || s.group(1).equals(target))
                && (s.group(3) == null ? !named(info, s.group(2)).isEmpty() : info.methods().contains(s.group(2) + s.group(3))));
    }

    /** Whether Mixin accepts the handler for a target method {@code name + desc}. */
    private static boolean fits(MethodNode handler, String injector, String name, String desc, boolean isStatic) {
        boolean handlerStatic = (handler.access & Opcodes.ACC_STATIC) != 0;
        if (!name.startsWith("<") && (isStatic && !handlerStatic || injector.equals(INJECT) && isStatic != handlerStatic)) return false;
        Type[] target = Type.getArgumentTypes(desc);
        Type returns = Type.getReturnType(desc);
        Type[] all = Type.getArgumentTypes(handler.desc);
        int n = 0;
        while (n < all.length && !has(handler, n, EXTRAS + "sugar/")) n++;
        List<Type> args = Arrays.asList(all).subList(0, n);
        if (injector.equals(INJECT)) {
            int cb = 0;
            while (cb < n && !args.get(cb).getDescriptor().equals(CALLBACK) && !args.get(cb).getDescriptor().equals(CALLBACK_RETURNABLE)) cb++;
            if (cb == n) return true; // no callback parameter: not a shape to judge
            if (!args.get(cb).getDescriptor().equals(returns.getSort() == Type.VOID ? CALLBACK : CALLBACK_RETURNABLE)) return false;
            return cb == 0 || cb == target.length && prefix(handler, args, 0, cb, target);
        }
        int operation = 0;
        while (operation < n && !args.get(operation).getDescriptor().equals(OPERATION)) operation++;
        if (injector.equals(WRAP_METHOD)) {
            return operation == n || operation == target.length && prefix(handler, args, 0, operation, target)
                    && (returns.equals(Type.getReturnType(handler.desc)) || returns.getSort() >= Type.ARRAY);
        }
        if (operation < n) return prefix(handler, args, operation + 1, n, target);
        if (!VALUE_THEN_TARGET.contains(injector) || n == 0) return true;
        if (injector.equals(MODIFY_RETURN) && !returns.equals(args.get(0)) && !has(handler, 0, MIXIN + "injection/Coerce;")) return false;
        return prefix(handler, args, 1, n, target);
    }

    /** Whether the handler's parameters {@code from} to {@code to} are the first parameters of the target method. */
    private static boolean prefix(MethodNode handler, List<Type> args, int from, int to, Type[] target) {
        if (to - from > target.length) return false;
        for (int i = from; i < to; i++) {
            if (!args.get(i).equals(target[i - from]) && !has(handler, i, MIXIN + "injection/Coerce;")) return false;
        }
        return true;
    }

    /** A shadow, overwrite, accessor or invoker of a mixin class whose member the target lacks; null when it is there or not judged. */
    private static String member(MethodNode m, AnnotationNode a, NativeClasses1201.Info info) {
        String missing = accessor(m, a, info);
        if (missing != null) return missing + ": the member is not" + INSTALLED;
        boolean shadow = a.desc.equals(MIXIN + "Shadow;");
        if (!shadow && !a.desc.equals(MIXIN + "Overwrite;") || value(a, "aliases") != null) return null;
        String prefix = shadow ? value(a, "prefix") instanceof String p ? p : "shadow$" : "";
        String name = m.name.startsWith(prefix) ? m.name.substring(prefix.length()) : m.name;
        if (info.methods().contains(name + m.desc) || !supersKnown(info)) return null;
        return name + ": the " + (shadow ? "@Shadow" : "@Overwrite") + " method is not" + INSTALLED;
    }

    /** The member an {@code @Accessor}/{@code @Invoker} names, when the target lacks it with that type; else null. */
    private static String accessor(MethodNode m, AnnotationNode a, NativeClasses1201.Info info) {
        boolean invoker = a.desc.equals(MIXIN + "gen/Invoker;");
        if (!invoker && !a.desc.equals(MIXIN + "gen/Accessor;")) return null;
        String name = value(a, "value") instanceof String s && !s.isEmpty() ? s : Mixin1201.impliedName(m.name, invoker);
        if (name == null || !name.matches("[A-Za-z0-9_$<>]+")) return null;
        if (invoker) {
            String desc = name.equals("<init>") ? m.desc.substring(0, m.desc.indexOf(')') + 1) + "V" : m.desc;
            return info.methods().contains(name + desc) ? null : name;
        }
        Type[] args = Type.getArgumentTypes(m.desc);
        Type type = args.length == 1 ? args[0] : Type.getReturnType(m.desc);
        return args.length > 1 || type.getSort() == Type.VOID || info.fields().contains(name + ":" + type.getDescriptor()) ? null : name;
    }

    /** A member that is not declared by the class itself may come from a super class: only a class right under Object is judged. */
    private static boolean supersKnown(NativeClasses1201.Info info) {
        return info.supers().isEmpty() || info.supers().get(0).equals("java/lang/Object") || info.supers().get(0).equals("java/lang/Record");
    }

    private static List<String> named(NativeClasses1201.Info info, String name) {
        List<String> out = new ArrayList<>();
        for (String m : info.methods()) if (m.startsWith(name + "(")) out.add(m.substring(name.length()));
        return out;
    }

    /** The injector's method selectors; empty when one of them is of a form not judged here (a pattern, a quantifier). */
    private static List<Matcher> selectors(AnnotationNode a) {
        List<Matcher> out = new ArrayList<>();
        Object v = value(a, "method");
        for (Object o : v instanceof List<?> l ? l : v == null ? List.of() : List.of(v)) {
            Matcher m = SELECTOR.matcher(String.valueOf(o));
            if (!m.matches()) return List.of();
            out.add(m);
        }
        return out;
    }

    private static Object value(AnnotationNode a, String key) {
        if (a.values != null) for (int i = 0; i + 1 < a.values.size(); i += 2) if (key.equals(a.values.get(i))) return a.values.get(i + 1);
        return null;
    }

    private static List<AnnotationNode> annotations(MethodNode m) {
        return annotations(m.invisibleAnnotations, m.visibleAnnotations);
    }

    private static List<AnnotationNode> annotations(List<AnnotationNode> a, List<AnnotationNode> b) {
        List<AnnotationNode> out = new ArrayList<>();
        if (a != null) out.addAll(a);
        if (b != null) out.addAll(b);
        return out;
    }

    private static boolean has(MethodNode m, int parameter, String prefix) {
        for (List<AnnotationNode>[] all : Arrays.asList(m.invisibleParameterAnnotations, m.visibleParameterAnnotations)) {
            if (all == null || parameter >= all.length || all[parameter] == null) continue;
            for (AnnotationNode a : all[parameter]) if (a.desc.startsWith(prefix)) return true;
        }
        return false;
    }
}
