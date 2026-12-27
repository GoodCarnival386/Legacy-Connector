package org.kylebeep.legacyconnector.loader.transform;

import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/**
 * {@code Type.getType(String)} as ASM 4 and 5 had it, for coremods: anything that is no descriptor became a type that gave the text back as its internal name, so
 * {@code Type.getType("my/mod/Hooks")} worked as the owner of a call a GeneratorAdapter wrote (Shoulder Surfing's hook in the player's ray trace). ASM 6+ throws
 * "Invalid descriptor", and the coremod lost that patch.
 */
public final class CompatType {
    private static final String TYPE = "org/objectweb/asm/Type";
    private static final String DESC = "(Ljava/lang/String;)Lorg/objectweb/asm/Type;";

    private CompatType() {}

    public static Type getType(String descriptor) {
        try {
            return Type.getType(descriptor);
        } catch (IllegalArgumentException e) {
            if (descriptor.isEmpty()) throw e;
            return Type.getObjectType(descriptor);
        }
    }

    /** The class with its calls of {@code Type.getType(String)} sent here, or {@code bytes} itself when it has none. */
    static byte[] apply(byte[] bytes) {
        String text = new String(bytes, java.nio.charset.StandardCharsets.ISO_8859_1);
        if (!text.contains(TYPE) || !text.contains("getType") || !text.contains(DESC)) return bytes;
        ClassReader reader = new ClassReader(bytes);
        ClassWriter writer = new ClassWriter(0);
        reader.accept(new ClassVisitor(Opcodes.ASM9, writer) {
            @Override
            public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                return new MethodVisitor(Opcodes.ASM9, super.visitMethod(access, name, desc, signature, exceptions)) {
                    @Override
                    public void visitMethodInsn(int opcode, String owner, String called, String calledDesc, boolean itf) {
                        boolean lenient = opcode == Opcodes.INVOKESTATIC && owner.equals(TYPE) && called.equals("getType") && calledDesc.equals(DESC);
                        super.visitMethodInsn(opcode, lenient ? "org/kylebeep/legacyconnector/loader/transform/CompatType" : owner, called, calledDesc, itf);
                    }
                };
            }
        }, 0);
        return writer.toByteArray();
    }
}
