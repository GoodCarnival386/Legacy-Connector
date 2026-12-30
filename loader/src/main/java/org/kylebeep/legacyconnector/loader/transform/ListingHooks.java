package org.kylebeep.legacyconnector.loader.transform;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Hooks of coremods that add subtypes to an item's or block's creative listing. Forge has the listing methods on clients only, so mods mark such a hook
 * client-only, and a hook library (HookLib and its copies) reads the mark from the hook class's file and leaves the hook out on a dedicated server. The layer
 * asks for the listing on both sides, since each listed subtype is an item of its own (see {@link SideOnlyStripper}): without the hook a server registers fewer
 * items than its clients. A coremod on a server is therefore shown these hooks without the mark.
 */
final class ListingHooks {
    private ListingHooks() {}

    private static final Set<String> LISTINGS = Set.of("getSubBlocks", "getSubItems", "func_149666_a", "func_150895_a", "func_71879_a", "func_77633_a",
            // the tabs a listing is asked for: with fewer tabs a server lists fewer subtypes
            "getCreativeTabs", "getCreativeTab", "func_77640_w", "getCreativeTabToDisplayOn", "func_149708_J");
    private static final byte[] MARK = "/SideOnly;".getBytes(StandardCharsets.UTF_8);

    /** {@code Block.getSubBlocks}, {@code Item.getSubItems} (mapped or SRG name, also up to 1.6.4), or a method that names the tabs they are asked for. */
    static boolean isListing(String method) {
        return LISTINGS.contains(method);
    }

    /** A client-marked static listing hook (by its name or annotated target) that names no client class. */
    static boolean isHook(MethodNode m) {
        return (m.access & Opcodes.ACC_STATIC) != 0 && (hasClientMark(m.visibleAnnotations) || hasClientMark(m.invisibleAnnotations))
                && (hasOther(m.visibleAnnotations) || hasOther(m.invisibleAnnotations))
                && (isListing(m.name) || targets(m.visibleAnnotations) || targets(m.invisibleAnnotations)) && !SideOnlyStripper.namesClientClass(m);
    }

    /** The class file as a dedicated server's coremods see it; the same array when it has no such hook. */
    static byte[] forServer(byte[] bytes) {
        if (!contains(bytes, MARK)) return bytes;
        ClassNode node = new ClassNode();
        ClassReader reader;
        try {
            reader = new ClassReader(bytes);
            reader.accept(node, 0);
        } catch (RuntimeException unreadable) {
            return bytes;
        }
        boolean changed = false;
        for (MethodNode m : node.methods) {
            if (!isHook(m)) continue;
            changed |= unmark(m.visibleAnnotations);
            changed |= unmark(m.invisibleAnnotations);
        }
        if (!changed) return bytes;
        ClassWriter w = new ClassWriter(reader, 0);
        node.accept(w);
        return w.toByteArray();
    }

    private static boolean unmark(List<AnnotationNode> annotations) {
        return annotations != null && annotations.removeIf(ListingHooks::isClientMark);
    }

    private static boolean isMark(AnnotationNode a) {
        return a.desc.endsWith("cpw/mods/fml/relauncher/SideOnly;") || a.desc.endsWith("net/minecraftforge/fml/relauncher/SideOnly;");
    }

    private static boolean isClientMark(AnnotationNode a) {
        if (!isMark(a) || a.values == null) return false;
        for (int i = 0; i + 1 < a.values.size(); i += 2) {
            if ("value".equals(a.values.get(i)) && a.values.get(i + 1) instanceof String[] value && value.length == 2
                    && value[0].equals(a.desc.substring(0, a.desc.length() - "SideOnly;".length()) + "Side;") && "CLIENT".equals(value[1])) return true;
        }
        return false;
    }

    private static boolean hasClientMark(List<AnnotationNode> annotations) {
        return annotations != null && annotations.stream().anyMatch(ListingHooks::isClientMark);
    }

    private static boolean hasOther(List<AnnotationNode> annotations) {
        return annotations != null && annotations.stream().anyMatch(a -> !isMark(a));
    }

    private static boolean targets(List<AnnotationNode> annotations) {
        if (annotations == null) return false;
        for (AnnotationNode a : annotations) {
            if (a.values == null) continue;
            for (int i = 1; i < a.values.size(); i += 2) if (a.values.get(i) instanceof String s && isListing(s)) return true;
        }
        return false;
    }

    private static boolean contains(byte[] bytes, byte[] wanted) {
        outer:
        for (int i = 0; i <= bytes.length - wanted.length; i++) {
            for (int j = 0; j < wanted.length; j++) if (bytes[i + j] != wanted[j]) continue outer;
            return true;
        }
        return false;
    }
}
