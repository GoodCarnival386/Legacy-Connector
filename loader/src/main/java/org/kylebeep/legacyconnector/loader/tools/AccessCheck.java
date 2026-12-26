package org.kylebeep.legacyconnector.loader.tools;

import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.zip.ZipFile;

/**
 * Offline access check of translated classes: a game member or class a mod uses that exists but is not open to it (private, package-private, or
 * protected seen from a class that is no subclass) fails with {@code IllegalAccessError} when the code runs, which a check that only asks whether the
 * symbol exists cannot see. Access transformers (the layer's and the mods') are applied before the question. Mixin classes are skipped: their code is
 * merged into the target. Mod classes are not the game's: access among them is the original's own. A {@code new} of a game class that is abstract
 * now ({@code InstantiationError}) is reported with them.
 */
public final class AccessCheck {
    private static final String MIXIN = "Lorg/spongepowered/asm/mixin/Mixin;";

    private final Function<String, byte[]> gameBytes;
    private final Map<String, ClassInfo> peers;
    private final Map<String, ClassNode> game = new HashMap<>();
    private final Set<String> absent = new HashSet<>();
    /** Classes an access transformer opens, and {@code owner member} entries ({@code name(desc)ret}, a field name, {@code *} or {@code *()}). */
    private final Set<String> openClasses = new HashSet<>();
    private final Set<String> openMembers = new HashSet<>();

    /**
     * @param gameBytes class files by internal name (null when the classpath has none), as the game has them without the layer's transformers
     * @param peers     the other classes of the mod set, for the supertypes of a mod class that extends one of them
     */
    public AccessCheck(Function<String, byte[]> gameBytes, Map<String, ClassInfo> peers) {
        this.gameBytes = gameBytes;
        this.peers = peers == null ? Map.of() : peers;
    }

    /** The class files the check's own classpath holds. */
    public static Function<String, byte[]> classpath(ClassLoader loader) {
        return name -> {
            try (InputStream in = loader.getResourceAsStream(name + ".class")) {
                return in == null ? null : in.readAllBytes();
            } catch (IOException e) {
                return null;
            }
        };
    }

    /** Adds the entries of an access transformer file; only those that open something count. */
    public void transformer(String text) {
        for (String line : text.split("\n")) {
            int comment = line.indexOf('#');
            String[] p = (comment < 0 ? line : line.substring(0, comment)).trim().split("\\s+");
            if (p.length < 2 || !(p[0].startsWith("public") || p[0].startsWith("protected"))) continue;
            String owner = p[1].replace('.', '/');
            if (p.length == 2) openClasses.add(owner);
            else openMembers.add(owner + " " + p[2]);
        }
    }

    /** The access transformers of every jar of a set: the game applies each to itself, so what one jar opens is open to all of them. */
    public void transformersOf(Iterable<Path> paths) {
        for (Path path : paths) transformerOf(path);
    }

    /** The access transformer of the jar at {@code path}, when it has one. */
    public void transformerOf(Path path) {
        try (ZipFile zip = new ZipFile(path.toFile())) {
            var e = zip.getEntry("META-INF/accesstransformer.cfg");
            if (e == null) return;
            try (InputStream in = zip.getInputStream(e)) {
                transformer(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
        } catch (IOException | RuntimeException ignored) {
            // not a zip: the other checks report it
        }
    }

    /** {@code what is not accessible -> the mod classes that use it}. */
    public Map<String, TreeSet<String>> check(Path translatedJar) throws IOException {
        Map<String, ClassNode> mod = new HashMap<>();
        try (ZipFile zip = new ZipFile(translatedJar.toFile())) {
            for (var en = zip.entries(); en.hasMoreElements(); ) {
                var entry = en.nextElement();
                if (!entry.getName().endsWith(".class") || entry.getName().startsWith("META-INF/")) continue;
                try (InputStream in = zip.getInputStream(entry)) {
                    ClassNode node = new ClassNode();
                    new ClassReader(in.readAllBytes()).accept(node, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                    mod.put(node.name, node);
                } catch (RuntimeException ignored) {
                    // unreadable class: the verifier reports it
                }
            }
        }
        Map<String, TreeSet<String>> out = new TreeMap<>();
        for (ClassNode node : mod.values()) {
            if (mixin(node)) continue;
            for (String s : supers(node.superName, node.interfaces)) type(mod, s, node.name, out);
            for (MethodNode m : node.methods) {
                for (AbstractInsnNode in : m.instructions) {
                    if (in instanceof FieldInsnNode f) member(mod, node.name, f.owner, f.name, f.desc, true, out);
                    else if (in instanceof MethodInsnNode c) member(mod, node.name, c.owner, c.name, c.desc, false, out);
                    else if (in instanceof TypeInsnNode t) {
                        type(mod, t.desc, node.name, out);
                        if (t.getOpcode() == Opcodes.NEW) instantiated(mod, t.desc, node.name, out);
                    }
                    else if (in instanceof LdcInsnNode l && l.cst instanceof Type t && t.getSort() == Type.OBJECT) type(mod, t.getInternalName(), node.name, out);
                    else if (in instanceof InvokeDynamicInsnNode d) {
                        for (Object arg : d.bsmArgs) {
                            if (arg instanceof Handle h) member(mod, node.name, h.getOwner(), h.getName(), h.getDesc(), h.getTag() <= Opcodes.H_PUTSTATIC, out);
                        }
                    }
                }
            }
        }
        return out;
    }

    private static List<String> supers(String superName, List<String> interfaces) {
        List<String> all = new ArrayList<>();
        if (superName != null) all.add(superName);
        if (interfaces != null) all.addAll(interfaces);
        return all;
    }

    private static boolean mixin(ClassNode node) {
        if (node.invisibleAnnotations != null) {
            for (AnnotationNode a : node.invisibleAnnotations) if (MIXIN.equals(a.desc)) return true;
        }
        return false;
    }

    private static boolean gameName(String name) {
        return name.startsWith("net/minecraft/") || name.startsWith("net/neoforged/") || name.startsWith("com/mojang/");
    }

    private ClassNode game(String name) {
        ClassNode node = game.get(name);
        if (node != null || absent.contains(name)) return node;
        byte[] bytes = gameBytes.apply(name);
        if (bytes == null) {
            absent.add(name);
            return null;
        }
        node = new ClassNode();
        new ClassReader(bytes).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        game.put(name, node);
        return node;
    }

    private void type(Map<String, ClassNode> mod, String name, String from, Map<String, TreeSet<String>> out) {
        if (name.startsWith("[")) {
            Type element = Type.getType(name).getElementType();
            if (element.getSort() != Type.OBJECT) return;
            name = element.getInternalName();
        }
        if (mod.containsKey(name) || !gameName(name)) return;
        ClassNode node = game(name);
        if (node != null && (node.access & Opcodes.ACC_PUBLIC) == 0 && !openClasses.contains(name)) {
            out.computeIfAbsent("class " + name, k -> new TreeSet<>()).add(from);
        }
    }

    private void instantiated(Map<String, ClassNode> mod, String name, String from, Map<String, TreeSet<String>> out) {
        if (mod.containsKey(name) || !gameName(name)) return;
        ClassNode node = game(name);
        if (node != null && (node.access & Opcodes.ACC_ABSTRACT) != 0) {
            out.computeIfAbsent("class " + name + " (abstract, instantiated)", k -> new TreeSet<>()).add(from);
        }
    }

    private void member(Map<String, ClassNode> mod, String from, String owner, String name, String desc, boolean field, Map<String, TreeSet<String>> out) {
        if (owner.startsWith("[")) return;
        type(mod, owner, from, out);
        // the JVM's resolution: the class, then its superinterfaces and its superclass
        List<String> queue = new ArrayList<>(List.of(owner));
        for (int i = 0; i < queue.size(); i++) {
            String at = queue.get(i);
            ClassNode node = mod.get(at);
            boolean ofMod = node != null;
            if (node == null) node = game(at);
            List<String> up;
            if (node != null) {
                Integer access = declared(node, name, desc, field);
                if (access != null) {
                    if (!ofMod && gameName(at) && !open(from, mod, at, name, desc, field, access)) {
                        out.computeIfAbsent((field ? "field " : "method ") + at + "." + name + (field ? ":" : "") + desc + " (" + word(access) + ")",
                                k -> new TreeSet<>()).add(from);
                    }
                    return;
                }
                if (name.equals("<init>")) return;
                up = supers(node.superName, node.interfaces);
            } else {
                ClassInfo peer = peers.get(at);
                if (peer == null) continue;
                up = supers(peer.superName, peer.interfaces);
            }
            for (String s : up) if (!queue.contains(s)) queue.add(s);
        }
    }

    private static Integer declared(ClassNode node, String name, String desc, boolean field) {
        if (field) {
            for (var f : node.fields) if (f.name.equals(name) && f.desc.equals(desc)) return f.access;
        } else {
            for (var m : node.methods) if (m.name.equals(name) && m.desc.equals(desc)) return m.access;
        }
        return null;
    }

    private boolean open(String from, Map<String, ClassNode> mod, String declaring, String name, String desc, boolean field, int access) {
        if ((access & Opcodes.ACC_PUBLIC) != 0) return true;
        String key = field ? name : name + desc;
        if (openMembers.contains(declaring + " " + key) || openMembers.contains(declaring + (field ? " *" : " *()"))) return true;
        return (access & Opcodes.ACC_PROTECTED) != 0 && subclass(mod, from, declaring);
    }

    private boolean subclass(Map<String, ClassNode> mod, String from, String of) {
        Set<String> seen = new HashSet<>();
        for (String at = from; at != null && seen.add(at); ) {
            if (at.equals(of)) return true;
            ClassNode node = mod.get(at);
            if (node == null) node = game(at);
            ClassInfo peer = node == null ? peers.get(at) : null;
            if (at.startsWith("java/")) return false;
            // a superclass from a jar outside this check (a library that is not in the set) may well be the game class: not reported
            if (node == null && peer == null) return true;
            at = node != null ? node.superName : peer.superName;
        }
        return false;
    }

    private static String word(int access) {
        if ((access & Opcodes.ACC_PRIVATE) != 0) return "private";
        return (access & Opcodes.ACC_PROTECTED) != 0 ? "protected" : "package-private";
    }
}
