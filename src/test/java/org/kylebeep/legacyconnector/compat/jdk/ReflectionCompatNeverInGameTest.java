package org.kylebeep.legacyconnector.compat.jdk;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.synth.NeverInGame;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;

/** A class that exists for linking only is not found by name; the synthesized classes of the game are. */
class ReflectionCompatNeverInGameTest {
    private static ClassLoader loader(String name, boolean never) {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT, name.replace('.', '/'), null, "java/lang/Object", null);
        if (never) cw.visitAnnotation(Type.getDescriptor(NeverInGame.class), true).visitEnd();
        cw.visitEnd();
        byte[] bytes = cw.toByteArray();
        return new ClassLoader(ReflectionCompatNeverInGameTest.class.getClassLoader()) {
            @Override
            protected Class<?> findClass(String asked) throws ClassNotFoundException {
                if (!asked.equals(name)) throw new ClassNotFoundException(asked);
                return defineClass(name, bytes, 0, bytes.length);
            }
        };
    }

    @Test
    void absentByNameWhenTheGameNeverHadIt() {
        String name = "legacyconnector_synth.v1_12_2.net.minecraftforge.client.event.TestOnlyElsewhere";
        assertThrows(ClassNotFoundException.class, () -> ReflectionCompat.forName(name, false, loader(name, true)));
    }

    @Test
    void foundWhenTheGameHadIt() throws Exception {
        String name = "legacyconnector_synth.v1_12_2.net.minecraftforge.client.event.TestInGame";
        ClassLoader loader = loader(name, false);
        assertSame(loader.loadClass(name), ReflectionCompat.forName(name, false, loader));
    }
}
