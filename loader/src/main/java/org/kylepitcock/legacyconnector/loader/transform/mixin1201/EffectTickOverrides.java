package org.kylepitcock.legacyconnector.loader.transform.mixin1201;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * 1.20.1 ticked poison, wither, regeneration, hunger, saturation and instant health/damage inside {@code MobEffect.applyEffectTick}; a legacy mod's
 * injection there saw (and could cancel) those ticks. 1.21.1 moved each into an override that does not call the base, so the injection never runs for
 * them. For a legacy mixin of the base method, this makes a copy that holds only its {@code applyEffectTick} injectors and what they call, targeting the
 * six overriding classes: the handlers land in each override at the same point (head before the effect's action, tail after it, a cancel skips the
 * action and keeps the effect through the row's {@code voidCancel} helper). The base method and every other mod's injection into it stay as they are,
 * so native 1.21.1 mods' handlers never see these effects' ticks, as in 1.21.1. Bad omen overrode the method in 1.20.1 too; absorption and raid omen
 * never ticked through it: not targeted.
 * <p>
 * A copy is made only when the handlers reach nothing that needs the base class itself (a shadow, accessor, invoker, overwrite or a field of the mixin):
 * those would not resolve in a subclass. Such a handler keeps running for the base method only; the note says so.
 */
public final class EffectTickOverrides {
    public static final String BASE = "net/minecraft/world/effect/MobEffect";
    public static final String METHOD = "applyEffectTick";
    public static final List<String> OVERRIDES = List.of(
            "net/minecraft/world/effect/PoisonMobEffect",
            "net/minecraft/world/effect/WitherMobEffect",
            "net/minecraft/world/effect/RegenerationMobEffect",
            "net/minecraft/world/effect/HungerMobEffect",
            "net/minecraft/world/effect/SaturationMobEffect",
            "net/minecraft/world/effect/HealOrHarmMobEffect");
    /** The copy's name: the original's, with this suffix (same package, so the mixin config names it). */
    public static final String SUFFIX = "$LegacyEffectTick";

    private EffectTickOverrides() {
    }

    /** The copy of {@code node} for the overriding effects, or null (not a mixin of the base method, or its handlers need the base class: noted). */
    public static ClassNode copy(ClassNode node, List<String> notes) {
        AnnotationNode mixin = mixinAnnotation(node);
        if (mixin == null || !targetsOnlyBase(mixin)) return null;
        if (!hasTickInjector(node)) return null;
        ClassNode copy = new ClassNode();
        node.accept(copy);
        copy.name = node.name + SUFFIX;
        Set<String> roots = new HashSet<>();
        for (MethodNode m : copy.methods) {
            for (List<AnnotationNode> list : java.util.Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
                if (list == null) continue;
                for (java.util.Iterator<AnnotationNode> it = list.iterator(); it.hasNext(); ) {
                    AnnotationNode a = it.next();
                    if (!isInjector(a)) continue;
                    List<String> kept = tickSelectors(a);
                    if (kept.isEmpty()) {
                        it.remove();
                        continue;
                    }
                    set(a, "method", new ArrayList<Object>(kept));
                    // each override has its own body: a point the base method had may be missing in some of them
                    remove(a, "require");
                    remove(a, "expect");
                    remove(a, "allow");
                    set(a, "require", 0);
                    roots.add(m.name + m.desc);
                }
            }
        }
        // what the handlers reach of the mixin class itself
        Set<String> reached = new HashSet<>(roots);
        Deque<String> work = new ArrayDeque<>(roots);
        while (!work.isEmpty()) {
            MethodNode m = method(copy, work.pop());
            if (m == null) continue;
            if (needsBase(m)) {
                if (notes != null) notes.add("Mixin " + node.name + ": its MobEffect.applyEffectTick handler uses a shadow, accessor, invoker or overwrite (" + m.name
                        + "), which a copy for the six effects 1.21.1 ticks in their own overrides cannot resolve; it runs for the base method only");
                return null;
            }
            for (AbstractInsnNode in : m.instructions) {
                if (in instanceof FieldInsnNode f && f.owner.equals(node.name)) {
                    if (notes != null) notes.add("Mixin " + node.name + ": its MobEffect.applyEffectTick handler reads the mixin's own field " + f.name
                            + ", which a copy for the six effects 1.21.1 ticks in their own overrides would not share; it runs for the base method only");
                    return null;
                }
                if (in instanceof MethodInsnNode c && c.owner.equals(node.name) && reached.add(c.name + c.desc)) work.push(c.name + c.desc);
                if (in instanceof InvokeDynamicInsnNode d) {
                    for (Object arg : d.bsmArgs) {
                        if (arg instanceof Handle h && h.getOwner().equals(node.name) && reached.add(h.getName() + h.getDesc())) work.push(h.getName() + h.getDesc());
                    }
                }
            }
        }
        // only the handlers and what they call: no constructor or initializer (Mixin would merge their field writes into the targets)
        copy.methods.removeIf(m -> !reached.contains(m.name + m.desc));
        for (MethodNode m : copy.methods) {
            for (AbstractInsnNode in : m.instructions) {
                if (in instanceof MethodInsnNode c && c.owner.equals(node.name)) c.owner = copy.name;
                if (in instanceof InvokeDynamicInsnNode d) {
                    for (int i = 0; i < d.bsmArgs.length; i++) {
                        if (d.bsmArgs[i] instanceof Handle h && h.getOwner().equals(node.name))
                            d.bsmArgs[i] = new Handle(h.getTag(), copy.name, h.getName(), h.getDesc(), h.isInterface());
                    }
                }
            }
        }
        copy.fields.clear();
        copy.interfaces.clear();
        copy.innerClasses.clear();
        copy.outerClass = null;
        copy.outerMethod = null;
        copy.outerMethodDesc = null;
        copy.nestHostClass = null;
        copy.nestMembers = null;
        copy.permittedSubclasses = null;
        AnnotationNode copied = mixinAnnotation(copy);
        remove(copied, "targets");
        List<Object> targets = new ArrayList<>();
        for (String o : OVERRIDES) targets.add(Type.getObjectType(o));
        set(copied, "value", targets);
        if (notes != null) notes.add("Mixin " + node.name + ": its MobEffect.applyEffectTick injector(s) also run in the six effects 1.21.1 ticks in their own overrides (poison, wither, regeneration, hunger, saturation, instant health/damage), through the copy " + copy.name);
        return copy;
    }

    private static boolean hasTickInjector(ClassNode node) {
        for (MethodNode m : node.methods) {
            for (List<AnnotationNode> list : java.util.Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
                if (list == null) continue;
                for (AnnotationNode a : list) if (isInjector(a) && !tickSelectors(a).isEmpty()) return true;
            }
        }
        return false;
    }

    private static AnnotationNode mixinAnnotation(ClassNode node) {
        for (List<AnnotationNode> list : java.util.Arrays.asList(node.invisibleAnnotations, node.visibleAnnotations)) {
            if (list == null) continue;
            for (AnnotationNode a : list) if (a.desc.equals("Lorg/spongepowered/asm/mixin/Mixin;")) return a;
        }
        return null;
    }

    private static boolean targetsOnlyBase(AnnotationNode mixin) {
        List<String> targets = new ArrayList<>();
        for (int i = 0; mixin.values != null && i + 1 < mixin.values.size(); i += 2) {
            if (!(mixin.values.get(i + 1) instanceof List<?> list)) continue;
            if (!mixin.values.get(i).equals("value") && !mixin.values.get(i).equals("targets")) continue;
            for (Object o : list) targets.add(o instanceof Type t ? t.getInternalName() : String.valueOf(o).replace('.', '/'));
        }
        return targets.equals(List.of(BASE));
    }

    private static boolean isInjector(AnnotationNode a) {
        return a.desc.startsWith("Lorg/spongepowered/asm/mixin/injection/") && !a.desc.endsWith("/At;") && !a.desc.endsWith("/Slice;")
                || a.desc.startsWith("Lcom/llamalad7/mixinextras/injector/");
    }

    /** The injector's selectors of {@code applyEffectTick}, without an owner (the copy's targets are the subclasses). */
    private static List<String> tickSelectors(AnnotationNode a) {
        List<String> out = new ArrayList<>();
        for (int i = 0; a.values != null && i + 1 < a.values.size(); i += 2) {
            if (!"method".equals(a.values.get(i)) || !(a.values.get(i + 1) instanceof List<?> list)) continue;
            for (Object o : list) {
                String s = String.valueOf(o);
                if (s.startsWith("L") && s.indexOf(';') > 0) {
                    String owner = s.substring(1, s.indexOf(';'));
                    if (!owner.equals(BASE)) continue;
                    s = s.substring(s.indexOf(';') + 1);
                }
                int paren = s.indexOf('(');
                if ((paren < 0 ? s : s.substring(0, paren)).equals(METHOD)) out.add(s);
            }
        }
        return out;
    }

    private static boolean needsBase(MethodNode m) {
        for (List<AnnotationNode> list : java.util.Arrays.asList(m.visibleAnnotations, m.invisibleAnnotations)) {
            if (list == null) continue;
            for (AnnotationNode a : list) {
                if (a.desc.equals("Lorg/spongepowered/asm/mixin/Shadow;") || a.desc.equals("Lorg/spongepowered/asm/mixin/Overwrite;")
                        || a.desc.equals("Lorg/spongepowered/asm/mixin/gen/Accessor;") || a.desc.equals("Lorg/spongepowered/asm/mixin/gen/Invoker;")) return true;
            }
        }
        return false;
    }

    private static MethodNode method(ClassNode node, String nameDesc) {
        for (MethodNode m : node.methods) if ((m.name + m.desc).equals(nameDesc)) return m;
        return null;
    }

    private static void remove(AnnotationNode a, String key) {
        for (int i = 0; a.values != null && i + 1 < a.values.size(); i += 2) {
            if (key.equals(a.values.get(i))) {
                a.values.remove(i + 1);
                a.values.remove(i);
                return;
            }
        }
    }

    private static void set(AnnotationNode a, String key, Object value) {
        if (a.values == null) a.values = new ArrayList<>();
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if (key.equals(a.values.get(i))) {
                a.values.set(i + 1, value);
                return;
            }
        }
        a.values.add(key);
        a.values.add(value);
    }
}
