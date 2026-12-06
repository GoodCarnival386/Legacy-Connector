package org.kylepitcock.legacyconnector.loader.transform;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/**
 * Stand-in for {@link ClassWriter} in coremod classes written against ASM 5: they build methods on a writer that has not
 * been given a class yet and emit compressed frames, which ASM 9 rejects until a class version is known (it treats an
 * unset version as 1.0). The writer starts out as a modern class; the real {@code visit} replaces that.
 *
 * <p>Frame computation ({@code COMPUTE_FRAMES}) loads the merged types: under LaunchWrapper ASM itself lived in the launch class loader and
 * saw Minecraft and every mod. Here ASM is the layer's, so the classes are looked up in the coremods' stand-in launch class loader
 * (legacy jars over the shim). Without it ASJCore's packet completer failed on every packet class naming a Minecraft type
 * ({@code TypeNotPresentException: net/minecraft/util/IChatComponent}) and left Alfheim's packets without their constructors.</p>
 */
public class CompatClassWriter extends ClassWriter {
    private static volatile ClassLoader framesLoader;

    /** The class loader frame computation resolves types in (the coremods' launch class loader), or null for ASM's default. */
    static void framesLoader(ClassLoader loader) {
        framesLoader = loader;
    }

    public CompatClassWriter(int flags) {
        super(flags);
        visit(Opcodes.V1_8, 0, "legacyconnector/Placeholder", null, "java/lang/Object", null);
    }

    public CompatClassWriter(ClassReader reader, int flags) {
        super(reader, flags);
    }

    @Override
    protected ClassLoader getClassLoader() {
        ClassLoader loader = framesLoader;
        return loader != null ? loader : super.getClassLoader();
    }
}
