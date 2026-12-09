package org.kylepitcock.legacyconnector.loader.transform;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnList;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Runtime dependency downloaders that libraries shade into the mods using them, turned off: they fetch Maven libraries into
 * LaunchWrapper's class path at coremod time, which the layer has no use for. The jars they add would load untranslated,
 * the libraries they list are the ones Minecraft 1.21.1 ships itself (fastutil, JOML, Brigadier, DataFixerUpper) or
 * back-ports for old Java, and a failure inside them aborts the coremod's static initializer and with it the whole mod.
 *
 * <ul>
 *   <li>FalsePattern's Deploader ({@code <shade prefix>/falsepattern/deploader/DeploaderStub}): {@code bootstrap(Z)V} unpacks
 *   and starts the deploader jar, {@code runDepLoader()V} downloads every dependency list it found; both become no-ops.</li>
 * </ul>
 */
final class DependencyLoaderStubs {
    private DependencyLoaderStubs() {}

    /** Number of downloader entry points emptied in this class. */
    static int apply(ClassNode node) {
        if (!node.name.endsWith("falsepattern/deploader/DeploaderStub")) return 0;
        int n = 0;
        for (MethodNode m : node.methods) {
            boolean entry = (m.access & Opcodes.ACC_STATIC) != 0 && m.desc.endsWith(")V")
                    && (m.name.equals("bootstrap") || m.name.equals("runDepLoader"));
            if (!entry) continue;
            m.instructions = new InsnList();
            m.instructions.add(new InsnNode(Opcodes.RETURN));
            m.tryCatchBlocks.clear();
            m.localVariables = null;
            m.maxStack = 0;
            m.maxLocals = org.objectweb.asm.Type.getArgumentsAndReturnSizes(m.desc) >> 2;
            n++;
        }
        return n;
    }
}
