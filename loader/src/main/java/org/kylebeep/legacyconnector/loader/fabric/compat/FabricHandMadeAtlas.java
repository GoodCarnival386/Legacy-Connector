package org.kylebeep.legacyconnector.loader.fabric.compat;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * A mod of 1.18 could make a texture atlas of its own and stitch it while the models loaded. 1.21.1 has no such stitching (atlases come from data files), so
 * the atlas stays empty and the first hook that asks it for a sprite ends the game. Those drawing hooks are left out; the game draws what it drew without the
 * mod.
 */
public final class FabricHandMadeAtlas {
    private static final String ATLAS = "net/minecraft/client/renderer/texture/TextureAtlas";

    private FabricHandMadeAtlas() {}

    public static void leaveOut(Map<String, byte[]> entries, List<String> notes) {
        Set<String> atlases = new HashSet<>();
        for (var e : entries.entrySet()) {
            if (!e.getKey().endsWith(".class") || !mentions(e.getValue())) continue;
            ClassNode node = read(e.getValue());
            boolean makes = false;
            for (MethodNode m : node.methods) for (AbstractInsnNode in : m.instructions) makes |= in instanceof TypeInsnNode t && t.getOpcode() == Opcodes.NEW && t.desc.equals(ATLAS);
            if (!makes) continue;
            for (FieldNode f : node.fields) if ((f.access & Opcodes.ACC_STATIC) != 0 && f.desc.equals("L" + ATLAS + ";")) atlases.add(node.name + "." + f.name);
        }
        if (atlases.isEmpty()) return;
        for (var e : entries.entrySet()) {
            if (!e.getKey().endsWith(".class") || !mentions(e.getValue())) continue;
            ClassNode node = read(e.getValue());
            boolean changed = false;
            for (MethodNode m : node.methods) {
                if (!hook(m) || !asks(m, atlases)) continue;
                strip(m.visibleAnnotations);
                strip(m.invisibleAnnotations);
                notes.add("Mixin " + node.name + "." + m.name + ": left out, it draws from a texture atlas the mod stitched itself, which 1.21.1 cannot do");
                changed = true;
            }
            if (!changed) continue;
            ClassWriter writer = new ClassWriter(0);
            node.accept(writer);
            e.setValue(writer.toByteArray());
        }
    }

    private static boolean mentions(byte[] data) {
        return new String(data, java.nio.charset.StandardCharsets.ISO_8859_1).contains(ATLAS);
    }

    private static ClassNode read(byte[] data) {
        ClassNode node = new ClassNode();
        new ClassReader(data).accept(node, 0);
        return node;
    }

    private static boolean injector(AnnotationNode a) {
        return a.desc.startsWith("Lorg/spongepowered/asm/mixin/injection/") || a.desc.startsWith("Lcom/llamalad7/mixinextras/injector/");
    }

    private static boolean hook(MethodNode m) {
        return m.visibleAnnotations != null && m.visibleAnnotations.stream().anyMatch(FabricHandMadeAtlas::injector)
                || m.invisibleAnnotations != null && m.invisibleAnnotations.stream().anyMatch(FabricHandMadeAtlas::injector);
    }

    private static void strip(List<AnnotationNode> annotations) {
        if (annotations != null) annotations.removeIf(FabricHandMadeAtlas::injector);
    }

    private static boolean asks(MethodNode m, Set<String> atlases) {
        boolean reads = false, sprite = false;
        for (AbstractInsnNode in : m.instructions) {
            reads |= in instanceof FieldInsnNode f && f.getOpcode() == Opcodes.GETSTATIC && atlases.contains(f.owner + "." + f.name);
            // or the helper a moved call goes through, which takes the atlas first
            sprite |= in instanceof MethodInsnNode c && c.name.equals("getSprite") && (c.owner.equals(ATLAS) || c.desc.startsWith("(L" + ATLAS + ";"));
        }
        return reads && sprite;
    }
}
