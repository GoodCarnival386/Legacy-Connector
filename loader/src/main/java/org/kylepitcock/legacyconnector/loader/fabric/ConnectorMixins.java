package org.kylepitcock.legacyconnector.loader.fabric;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * What Sinytra Connector's mixin step cannot take, off a translated mixin class:
 * <ul>
 * <li>{@code remap = false}: Connector maps such strings itself and loses the ones it does not know; the names are final here.</li>
 * <li>An injector with an injection point class of the mod's own ({@code @At("my.mod.BeforeFoo")}): Connector asks Mixin for the point while mods are still
 * being located, when no mod class can be loaded, and stops the whole launch.</li>
 * <li>An injector whose place 1.21.1 does not have: the method is there, but neither Mojang's nor NeoForge's code of it makes the call, field access or
 * construction the {@code @At} names. It would do nothing in the game either; Connector counts it as a failing mixin and stops the first start with a list
 * (its mixin safeguard). A place that only NeoForge's patch moved is left alone: finding it is what Connector's adapter is for.</li>
 * </ul>
 */
final class ConnectorMixins {
    private static final String AT = "Lorg/spongepowered/asm/mixin/injection/At;";
    private static final String MIXIN = "Lorg/spongepowered/asm/mixin/Mixin;";
    private static final String SURROGATE = "Lorg/spongepowered/asm/mixin/injection/Surrogate;";
    private static final Pattern METHOD = Pattern.compile("^(?:L([^;*]+);)?([A-Za-z0-9_$<>]+)(\\(.*)?$");
    private static final Pattern MEMBER = Pattern.compile("^(?:L([^;*]+);)?([A-Za-z0-9_$<>]+)(\\([^*]*|:[^*]+)?$");
    private static final Pattern CLASS = Pattern.compile("^(?:L([A-Za-z0-9_$/]+);|([A-Za-z0-9_$/]+))$");

    private ConnectorMixins() {}

    static byte[] fit(byte[] data, Set<String> own, GameCode game, List<String> notes) {
        String raw = new String(data, StandardCharsets.ISO_8859_1);
        if (!raw.contains("Lorg/spongepowered/asm/mixin/") && !raw.contains("Lcom/llamalad7/mixinextras/")) return data;
        ClassNode node = new ClassNode();
        new ClassReader(data).accept(node, 0);
        int[] removed = {0};
        dropRemap(node.visibleAnnotations, removed);
        dropRemap(node.invisibleAnnotations, removed);
        for (var f : node.fields) {
            dropRemap(f.visibleAnnotations, removed);
            dropRemap(f.invisibleAnnotations, removed);
        }
        List<String> targets = targets(node);
        Set<String> dropped = new HashSet<>();
        for (MethodNode m : node.methods) {
            dropRemap(m.visibleAnnotations, removed);
            dropRemap(m.invisibleAnnotations, removed);
            if (m.visibleAnnotations == null) continue;
            List<AnnotationNode> out = new ArrayList<>();
            for (AnnotationNode a : m.visibleAnnotations) {
                if (!FabricNames.mixinAnnotation(a.desc)) continue;
                String why = ownPoint(a, own) ? "its injection point is a class of the mod, which Sinytra Connector cannot load while it adapts mixins"
                        : game.known() ? noPlace(a, targets, game) : null;
                if (why == null) continue;
                out.add(a);
                notes.add("Mixin " + node.name + "." + m.name + ": injection dropped, " + why);
            }
            if (out.isEmpty()) continue;
            removed[0]++;
            m.visibleAnnotations.removeAll(out);
            if (m.visibleAnnotations.stream().anyMatch(a -> FabricNames.mixinAnnotation(a.desc))) continue;
            dropped.add(m.name);
            // a plain method of a mixin now: it may not be static and visible, and nothing fills annotated parameters (@Local, @Share)
            m.access = m.access & ~(Opcodes.ACC_PUBLIC | Opcodes.ACC_PROTECTED) | Opcodes.ACC_PRIVATE;
            m.visibleParameterAnnotations = null;
            m.invisibleParameterAnnotations = null;
        }
        // the other signatures of a handler that is gone
        for (MethodNode m : node.methods) if (dropped.contains(m.name) && !has(m, SURROGATE) && m.visibleAnnotations != null
                && m.visibleAnnotations.stream().anyMatch(a -> FabricNames.mixinAnnotation(a.desc))) dropped.remove(m.name);
        if (!dropped.isEmpty()) node.methods.removeIf(m -> dropped.contains(m.name) && has(m, SURROGATE));
        if (removed[0] == 0) return data;
        ClassWriter w = new ClassWriter(0);
        node.accept(w);
        return w.toByteArray();
    }

    private static boolean has(MethodNode m, String desc) {
        return m.visibleAnnotations != null && m.visibleAnnotations.stream().anyMatch(a -> a.desc.equals(desc));
    }

    private static List<String> targets(ClassNode node) {
        List<String> out = new ArrayList<>();
        for (List<AnnotationNode> as : java.util.Arrays.asList(node.visibleAnnotations, node.invisibleAnnotations)) {
            if (as == null) continue;
            for (AnnotationNode a : as) {
                if (!a.desc.equals(MIXIN)) continue;
                for (String key : new String[] {"value", "targets"}) for (Object o : list(value(a, key))) {
                    out.add(o instanceof Type t ? t.getInternalName() : String.valueOf(o).replace('.', '/'));
                }
            }
        }
        return out;
    }

    /** Why the injector applies nowhere in 1.21.1, or null when it does or when that cannot be told. */
    private static String noPlace(AnnotationNode injector, List<String> targets, GameCode game) {
        List<?> methods = list(value(injector, "method")), ats = list(value(injector, "at"));
        if (methods.isEmpty() || ats.isEmpty()) return null;
        String missing = null;
        for (Object at : ats) {
            if (!(at instanceof AnnotationNode a) || !a.desc.equals(AT) || !(value(a, "target") instanceof String target)) return null;
            boolean looked = false;
            for (Object selector : methods) {
                Matcher m = METHOD.matcher(String.valueOf(selector));
                if (!m.matches()) return null;
                for (String owner : m.group(1) != null ? List.of(m.group(1)) : targets) {
                    for (ClassNode c : new ClassNode[] {game.clean(owner), game.host(owner)}) {
                        if (c == null) return null;
                        boolean found = false;
                        for (MethodNode code : c.methods) {
                            if (!code.name.equals(m.group(2)) || m.group(3) != null && !code.desc.equals(m.group(3))) continue;
                            found = true;
                            Boolean there = place(a, target, code);
                            if (there == null || there) return null;
                        }
                        // a method that is not there is not this rule's: Mixin and Connector pass over it
                        if (!found) return null;
                        looked = true;
                    }
                }
            }
            if (!looked) return null;
            missing = "nothing in " + methods.get(0) + " of 1.21.1 matches " + target;
        }
        return missing;
    }

    /** Whether the code has the injection point; null when the kind of point or its target is not one this reads. */
    private static Boolean place(AnnotationNode at, String target, MethodNode code) {
        String kind = String.valueOf(value(at, "value"));
        int colon = kind.indexOf(':');
        if (colon >= 0) kind = kind.substring(0, colon);
        Object ordinal = value(at, "ordinal");
        int skip = ordinal instanceof Integer i && i > 0 ? i : 0;
        target = target.replace(" ", "");
        switch (kind) {
            case "INVOKE", "INVOKE_ASSIGN", "INVOKE_STRING", "FIELD" -> {
                boolean field = kind.equals("FIELD");
                Matcher m = MEMBER.matcher(target);
                if (!m.matches()) return null;
                String desc = m.group(3) == null ? null : field ? m.group(3).substring(1) : m.group(3);
                if (desc != null && field == m.group(3).startsWith("(")) return null;
                for (AbstractInsnNode in : code.instructions) {
                    boolean hit = field ? in instanceof FieldInsnNode f && matches(m, desc, f.owner, f.name, f.desc)
                            : in instanceof MethodInsnNode c && matches(m, desc, c.owner, c.name, c.desc);
                    if (hit && skip-- == 0) return true;
                }
                return false;
            }
            case "NEW" -> {
                Matcher m = CLASS.matcher(target);
                if (!m.matches()) return null;
                String type = m.group(1) != null ? m.group(1) : m.group(2);
                for (AbstractInsnNode in : code.instructions) {
                    if (in.getOpcode() == Opcodes.NEW && ((TypeInsnNode) in).desc.equals(type) && skip-- == 0) return true;
                }
                return false;
            }
            default -> {
                return null;
            }
        }
    }

    private static boolean matches(Matcher want, String desc, String owner, String name, String is) {
        return want.group(2).equals(name) && (want.group(1) == null || want.group(1).equals(owner)) && (desc == null || desc.equals(is));
    }

    /** Whether an {@code @At} in the annotation names a class of the jar as its injection point. */
    private static boolean ownPoint(Object value, Set<String> own) {
        if (value instanceof List<?> l) return l.stream().anyMatch(o -> ownPoint(o, own));
        if (!(value instanceof AnnotationNode a) || a.values == null) return false;
        // a selector may follow the class: "my.mod.BeforeFoo:FIRST"
        if (a.desc.equals(AT) && value(a, "value") instanceof String s && own.contains(s.split(":", 2)[0].replace('.', '/'))) return true;
        return ownPoint(a.values, own);
    }

    private static Object value(AnnotationNode a, String key) {
        for (int i = 0; a.values != null && i + 1 < a.values.size(); i += 2) if (key.equals(a.values.get(i))) return a.values.get(i + 1);
        return null;
    }

    private static List<?> list(Object v) {
        return v == null ? List.of() : v instanceof List<?> l ? l : List.of(v);
    }

    private static void dropRemap(List<?> values, int[] removed) {
        if (values == null) return;
        for (Object o : values) {
            if (o instanceof List<?> l) dropRemap(l, removed);
            if (!(o instanceof AnnotationNode a) || a.values == null) continue;
            if (FabricNames.mixinAnnotation(a.desc)) {
                for (int i = 0; i + 1 < a.values.size(); ) {
                    if (!"remap".equals(a.values.get(i))) {
                        i += 2;
                        continue;
                    }
                    a.values.subList(i, i + 2).clear();
                    removed[0]++;
                }
            }
            dropRemap(a.values, removed);
        }
    }
}
