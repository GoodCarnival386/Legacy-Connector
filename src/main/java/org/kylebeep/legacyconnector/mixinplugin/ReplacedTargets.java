package org.kylebeep.legacyconnector.mixinplugin;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

/**
 * A game method that a mod's mixin replaces ({@code @Overwrite}, or a method merged over it) and a mixin of the layer hooks. Mixin stops the game there in two cases
 * (read in its {@code Injector.findTargetNodes} and {@code InjectionInfo.postInject}):
 * <ul>
 *   <li>the hook's priority is not above the priority of the mixin that replaced the method, whatever {@code require} says;</li>
 *   <li>the hook is required and the mod's body does not have its place.</li>
 * </ul>
 * A hook at the head or a return of the method, or around all of it, has its place in any body: Mixin lets it through, and so it stays as it is here.
 * The order in which the mixins of a class apply is fixed before {@link LegacyMixinPlugin} sees them, and from there on Mixin only compares the numbers. So
 * the number of the layer's mixin is raised above the other's while the class is made, no mixin changes its place, and the hook is not required. Mixins that
 * hook, or replace, a method the raised one adds are raised with it. Everything is put back afterwards.
 */
final class ReplacedTargets {
    /** One mixin of a class, in the order they apply; {@code node}: its class as Mixin keeps it. */
    record Entry(String name, boolean layer, int priority, ClassNode node) {}

    /** The new numbers (index in the list to number), and the layer's handler annotations that must not be required. */
    record Plan(Map<Integer, Integer> priorities, List<AnnotationNode> optional, List<String> notes) {}

    /** {@code to} must stay above {@code from} by {@code by} (0: not below). */
    private record Above(int from, int to, int by) {}

    private static final Set<String> NOT_MERGED = Set.of("Lorg/spongepowered/asm/mixin/Shadow;", "Lorg/spongepowered/asm/mixin/gen/Accessor;", "Lorg/spongepowered/asm/mixin/gen/Invoker;");

    static Plan plan(List<Entry> mixins) {
        Map<Integer, Integer> raised = new LinkedHashMap<>();
        List<AnnotationNode> optional = new ArrayList<>();
        List<String> notes = new ArrayList<>();
        Plan plan = new Plan(raised, optional, notes);
        if (mixins.stream().noneMatch(Entry::layer) || mixins.size() < 2) return plan;

        List<Above> rules = new ArrayList<>();
        Map<String, Integer> mergedBy = new HashMap<>();
        for (int i = 0; i < mixins.size(); i++) {
            for (MethodNode m : mixins.get(i).node().methods) {
                if (!merged(m)) continue;
                Integer before = mergedBy.get(m.name + m.desc);
                if (before == null) {
                    mergedBy.put(m.name + m.desc, i);
                } else if (mixins.get(i).priority() > mixins.get(before).priority()) {
                    rules.add(new Above(before, i, 1));
                    mergedBy.put(m.name + m.desc, i);
                } else {
                    rules.add(new Above(i, before, 0)); // Mixin leaves the second one out: it must go on doing so
                }
            }
        }
        boolean clash = false;
        for (int i = 0; i < mixins.size(); i++) {
            Entry e = mixins.get(i);
            for (MethodNode m : e.node().methods) {
                for (AnnotationNode a : HandlerAnnotations.of(m)) {
                    List<String> selectors = selectors(a);
                    if (selectors.isEmpty() || !insideBody(a)) continue;
                    for (var target : mergedBy.entrySet()) {
                        int by = target.getValue();
                        if (by == i || selectors.stream().noneMatch(s -> matches(s, target.getKey()))) continue;
                        Entry other = mixins.get(by);
                        boolean above = e.priority() > other.priority();
                        // another mod's hook that Mixin refuses is not the layer's to let through
                        if (above || e.layer()) rules.add(new Above(by, i, 1));
                        if (!e.layer()) continue;
                        if (!above) clash = true;
                        if (!other.layer()) {
                            optional.add(a);
                            notes.add(e.name() + "." + m.name + ": " + other.name() + " (priority " + other.priority() + ") replaces " + target.getKey());
                        }
                    }
                }
            }
        }
        if (!clash) return plan;

        long[] number = new long[mixins.size()];
        for (int i = 0; i < number.length; i++) number[i] = mixins.get(i).priority();
        boolean changed = true;
        for (int round = 0; changed && round <= mixins.size(); round++) {
            changed = false;
            for (Above r : rules) {
                if (number[r.to()] < number[r.from()] + r.by()) {
                    number[r.to()] = number[r.from()] + r.by();
                    changed = true;
                }
            }
        }
        for (long n : number) changed |= n > Integer.MAX_VALUE;
        if (changed) {
            notes.add("no numbers fit: two mixins hook methods of each other, Mixin decides");
            return plan;
        }
        for (int i = 0; i < number.length; i++) if (number[i] != mixins.get(i).priority()) raised.put(i, (int) number[i]);
        return plan;
    }

    /** Whether Mixin puts the method into the class: not a handler, a shadow, an accessor or a constructor. */
    private static boolean merged(MethodNode m) {
        if (m.name.startsWith("<") || (m.access & (Opcodes.ACC_ABSTRACT | Opcodes.ACC_SYNTHETIC)) != 0) return false;
        for (AnnotationNode a : HandlerAnnotations.of(m)) if (NOT_MERGED.contains(a.desc) || !selectors(a).isEmpty()) return false;
        return true;
    }

    private static List<String> selectors(AnnotationNode a) {
        List<String> out = new ArrayList<>();
        if (a.values != null) for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if (!"method".equals(a.values.get(i))) continue;
            Object value = a.values.get(i + 1);
            if (value instanceof List<?> l) for (Object s : l) if (s instanceof String t) out.add(t);
            if (value instanceof String t) out.add(t);
        }
        return out;
    }

    private static final Set<String> ANY_BODY = Set.of("HEAD", "RETURN", "TAIL");

    /** Whether the injector looks for a place in the body: the injection points of {@link #ANY_BODY} and {@code @WrapMethod} pass Mixin's check at any priority. */
    private static boolean insideBody(AnnotationNode injector) {
        if (injector.desc.endsWith("/WrapMethod;")) return false;
        for (int i = 0; i + 1 < injector.values.size(); i += 2) {
            if (!"at".equals(injector.values.get(i))) continue;
            List<?> points = injector.values.get(i + 1) instanceof List<?> l ? l : List.of(injector.values.get(i + 1));
            for (Object point : points) if (!(point instanceof AnnotationNode at) || !ANY_BODY.contains(String.valueOf(value(at)))) return true;
            return false;
        }
        return true; // @ModifyConstant, @Expression
    }

    private static Object value(AnnotationNode at) {
        if (at.values != null) for (int i = 0; i + 1 < at.values.size(); i += 2) if ("value".equals(at.values.get(i))) return at.values.get(i + 1);
        return null;
    }

    /** Whether the selector ({@code name}, {@code name(desc)}, {@code Lowner;name(desc)}, {@code name*}) takes the method {@code nameAndDesc}. */
    static boolean matches(String selector, String nameAndDesc) {
        String s = LegacyHookTargets.bare(selector);
        int paren = s.indexOf('('), end = nameAndDesc.indexOf('(');
        String name = paren < 0 ? s : s.substring(0, paren);
        if (paren >= 0 && !s.substring(paren).equals(nameAndDesc.substring(end))) return false;
        int quantifier = name.indexOf('{');
        if (quantifier > 0) name = name.substring(0, quantifier);
        while (name.endsWith("*") || name.endsWith("+")) name = name.substring(0, name.length() - 1);
        return name.equals(nameAndDesc.substring(0, end));
    }

    // --- applying a plan to Mixin's own objects

    private final Field priority;
    private final Field state;
    private Field stateNode;
    private final Map<Object, Integer> oldPriorities = new HashMap<>();
    private final Map<AnnotationNode, List<Object>> oldValues = new java.util.IdentityHashMap<>();

    ReplacedTargets(Class<?> mixinInfo) throws ReflectiveOperationException {
        priority = mixinInfo.getDeclaredField("priority");
        priority.setAccessible(true);
        state = mixinInfo.getDeclaredField("state");
        state.setAccessible(true);
    }

    /** Before the mixins of a class apply. */
    void prepare(String target, Collection<?> mixins) throws ReflectiveOperationException {
        restore(); // a class whose mixins failed never came to its end
        if (mixins.size() < 2) return;
        List<Entry> entries = new ArrayList<>();
        List<Object> infos = new ArrayList<>(mixins);
        for (Object info : infos) {
            IMixinInfo m = (IMixinInfo) info;
            Object s = state.get(info);
            if (s == null) return;
            if (stateNode == null) {
                stateNode = s.getClass().getDeclaredField("classNode");
                stateNode.setAccessible(true);
            }
            entries.add(new Entry(m.getClassName(), MixinSelfCheck.CONFIGS.contains(m.getConfig().getName()), m.getPriority(), (ClassNode) stateNode.get(s)));
        }
        Plan plan = plan(entries);
        for (AnnotationNode a : plan.optional()) {
            if (oldValues.containsKey(a)) continue;
            oldValues.put(a, a.values);
            List<Object> values = new ArrayList<>(a.values);
            int at = -1;
            for (int i = 0; i + 1 < values.size(); i += 2) if ("require".equals(values.get(i))) at = i;
            if (at < 0) values.addAll(List.of("require", 0));
            else values.set(at + 1, 0);
            a.values = values;
        }
        for (var e : plan.priorities().entrySet()) {
            Object info = infos.get(e.getKey());
            oldPriorities.put(info, entries.get(e.getKey()).priority());
            priority.set(info, e.getValue());
        }
        for (String note : plan.notes()) System.out.println("[LegacyConnector] hook of the layer on " + target.replace('/', '.') + " applies as far as a mod's own body has its place: " + note);
    }

    /** After them. */
    void restore() throws ReflectiveOperationException {
        for (var e : oldPriorities.entrySet()) priority.set(e.getKey(), e.getValue());
        oldPriorities.clear();
        oldValues.forEach((a, values) -> a.values = values);
        oldValues.clear();
    }
}
