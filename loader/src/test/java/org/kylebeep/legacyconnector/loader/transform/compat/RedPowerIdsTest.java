package org.kylebeep.legacyconnector.loader.transform.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

/** The mod's id question, with a configuration that answers 768 for "taken" and 0 for "none" and an original that always gives up (-1). */
class RedPowerIdsTest implements Opcodes {
    private static final String TAGS = "eloraam/core/TagFile";

    private static ClassNode tags() {
        ClassNode c = new ClassNode();
        c.visit(V21, ACC_PUBLIC, TAGS, null, "java/lang/Object", null);
        var init = c.visitMethod(ACC_PUBLIC, "<init>", "()V", null, null);
        init.visitVarInsn(ALOAD, 0);
        init.visitMethodInsn(INVOKESPECIAL, "java/lang/Object", "<init>", "()V", false);
        init.visitInsn(RETURN);
        var get = c.visitMethod(ACC_PUBLIC, "getInt", "(Ljava/lang/String;)I", null, null);
        get.visitVarInsn(ALOAD, 1);
        get.visitMethodInsn(INVOKEVIRTUAL, "java/lang/String", "length", "()I", false); // the number is the name's length
        get.visitInsn(IRETURN);
        return c;
    }

    private static ClassNode config(String name) {
        ClassNode c = new ClassNode();
        c.visit(V21, ACC_PUBLIC, name, null, "java/lang/Object", null);
        c.visitField(ACC_STATIC, "config", "L" + TAGS + ";", null, null);
        var clinit = c.visitMethod(ACC_STATIC, "<clinit>", "()V", null, null);
        clinit.visitTypeInsn(NEW, TAGS);
        clinit.visitInsn(DUP);
        clinit.visitMethodInsn(INVOKESPECIAL, TAGS, "<init>", "()V", false);
        clinit.visitFieldInsn(PUTSTATIC, name, "config", "L" + TAGS + ";");
        clinit.visitInsn(RETURN);
        for (String m : new String[] {"getItemID", "getBlockID"}) {
            var v = c.visitMethod(ACC_PUBLIC | ACC_STATIC, m, "(Ljava/lang/String;)I", null, null);
            v.visitInsn(ICONST_M1);
            v.visitInsn(IRETURN);
        }
        return c;
    }

    @Test
    void aConfiguredNumberIsUsedAsItStands() throws Exception {
        ClassNode config = config("eloraam/core/Config");
        assertEquals(2, RedPowerIds.apply(config));
        var loader = new ClassLoader(RedPowerIdsTest.class.getClassLoader()) {
            Class<?> add(ClassNode node) {
                ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_FRAMES);
                node.accept(w);
                byte[] b = w.toByteArray();
                return defineClass(node.name.replace('/', '.'), b, 0, b.length);
            }
        };
        loader.add(tags());
        Class<?> cls = loader.add(config);
        for (String m : new String[] {"getItemID", "getBlockID"}) {
            assertEquals(4, cls.getMethod(m, String.class).invoke(null, "item"));
            assertEquals(-1, cls.getMethod(m, String.class).invoke(null, ""), "none configured: the mod's own search");
        }
    }

    @Test
    void otherClassesAreLeftAlone() {
        assertEquals(1 + 1, RedPowerIds.apply(config("com/eloraam/redpower/core/Config")));
        assertEquals(0, RedPowerIds.apply(config("some/other/Config")));
    }
}
