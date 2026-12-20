package org.kylepitcock.legacyconnector.loader.transform;

import java.util.List;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * A recipe viewer plugin of a translated mod waits for its mod's constructor before it is built. The viewer (JEI) builds every plugin it finds by its
 * annotation in its own mod constructor, and mods are constructed in parallel. A plugin that reads in its constructor what its mod's constructor set up
 * (the machines a mod discovered from its config files) won that race on Forge; translated, the mod's constructor is slower, the plugin saw empty state
 * and its recipe categories had no recipe type. Each constructor of a class annotated {@code @mezz.jei.api.JeiPlugin} first calls
 * {@code ConstructionOrder1201.awaitOwner(<the class>)}, which returns at once when the mod is done (or is not a translated mod with an entry).
 */
final class RecipeViewerPlugins1201 {
    private RecipeViewerPlugins1201() {}

    static final String ANNOTATION = "Lmezz/jei/api/JeiPlugin;";
    static final String OWNER = "org/kylepitcock/legacyconnector/v1_20_1/ConstructionOrder1201";
    static final String NAME = "awaitOwner";
    static final String DESC = "(Ljava/lang/Class;)V";

    /** Adds the wait to each constructor of a plugin class; answers how many constructors got it. */
    static int apply(ClassNode node) {
        if (!annotated(node.visibleAnnotations) && !annotated(node.invisibleAnnotations)) return 0;
        int n = 0;
        for (MethodNode m : node.methods) {
            if (!m.name.equals("<init>") || m.instructions == null || m.instructions.size() == 0) continue;
            if (m.instructions.getFirst() instanceof LdcInsnNode ldc && ldc.getNext() instanceof MethodInsnNode call && call.owner.equals(OWNER)) continue;
            InsnList wait = new InsnList();
            // a static call before the super constructor: it does not touch the uninitialised this
            wait.add(new LdcInsnNode(Type.getObjectType(node.name)));
            wait.add(new MethodInsnNode(Opcodes.INVOKESTATIC, OWNER, NAME, DESC, false));
            m.instructions.insert(wait);
            m.maxStack = Math.max(m.maxStack, 1);
            n++;
        }
        return n;
    }

    private static boolean annotated(List<AnnotationNode> annotations) {
        if (annotations == null) return false;
        for (AnnotationNode a : annotations) if (ANNOTATION.equals(a.desc)) return true;
        return false;
    }
}
