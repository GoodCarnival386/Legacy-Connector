package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicInterpreter;

/**
 * A call row whose helper takes only the method's parameters is written for a static method. A call with a receiver must not be left with that receiver
 * on the stack (Entity Texture Features: {@code this.originalSkin = httpTexture.processLegacySkin(image)} failed verification at the putfield).
 */
class Mc1201StaticRowCallTest {
    private static final String TEXTURE = "net/minecraft/client/renderer/texture/HttpTexture";
    private static final String IMAGE = "Lcom/mojang/blaze3d/platform/NativeImage;";
    private static final String DESC = "(" + IMAGE + ")" + IMAGE;

    /** {@code void load(HttpTexture t, NativeImage i) { this.skin = t.name(i); }}, or the static call without the texture. */
    private static ClassNode mod(int opcode, String name) {
        ClassNode c = new ClassNode();
        c.version = Opcodes.V17;
        c.access = Opcodes.ACC_PUBLIC;
        c.name = "mod/Skin";
        c.superName = "java/lang/Object";
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, "load", "(L" + TEXTURE + ";" + IMAGE + ")V", null, null);
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        if (opcode != Opcodes.INVOKESTATIC) m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 2));
        m.instructions.add(new MethodInsnNode(opcode, TEXTURE, name, DESC, false));
        m.instructions.add(new FieldInsnNode(Opcodes.PUTFIELD, c.name, "skin", IMAGE));
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        m.maxStack = 3;
        m.maxLocals = 3;
        c.methods.add(m);
        return c;
    }

    private static MethodInsnNode call(MethodNode m) {
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c) return c;
        throw new AssertionError("no call");
    }

    /** Operand stack depth in front of the putfield: the object and its value are 2. */
    private static int depthAtStore(ClassNode c) throws Exception {
        MethodNode m = c.methods.get(0);
        m.maxStack = 8;
        var frames = new Analyzer<>(new BasicInterpreter()).analyze(c.name, m);
        for (int i = 0; i < m.instructions.size(); i++) if (m.instructions.get(i).getOpcode() == Opcodes.PUTFIELD) return frames[i].getStackSize();
        throw new AssertionError("no putfield");
    }

    @Test
    void aMethodThatIsAnInstanceMethodAgainIsCalledAsTheModWroteIt() throws Exception {
        ClassNode c = mod(Opcodes.INVOKEVIRTUAL, "processLegacySkin");
        Mc1201Hierarchy h = new Mc1201Hierarchy().add(c);
        Mc1201Migration.apply(c, h, Mc1201Tables.forSource("1.18.2"));
        MethodInsnNode call = call(c.methods.get(0));
        assertEquals(Opcodes.INVOKEVIRTUAL, call.getOpcode());
        assertEquals(TEXTURE, call.owner);
        assertEquals(2, depthAtStore(c));
    }

    @Test
    void theStaticCallOfAnOlderModStillGoesToTheHelper() throws Exception {
        ClassNode c = mod(Opcodes.INVOKESTATIC, "processLegacySkin");
        Mc1201Hierarchy h = new Mc1201Hierarchy().add(c);
        Mc1201Migration.apply(c, h, Mc1201Tables.forSource("1.16.5"));
        MethodInsnNode call = call(c.methods.get(0));
        assertEquals("org/kylebeep/legacyconnector/v1_20_1/migrate/ClientCompat", call.owner);
        assertEquals(2, depthAtStore(c));
    }

    @Test
    void aReceiverTheHelperCannotTakeIsRemovedFromTheStack() throws Exception {
        ClassNode c = mod(Opcodes.INVOKEVIRTUAL, "methodTheHostNoLongerHas");
        Mc1201Hierarchy h = new Mc1201Hierarchy().add(c);
        Mc1201Tables t = new Mc1201Tables();
        t.calls.put(TEXTURE + ".methodTheHostNoLongerHas" + DESC,
                new Mc1201Tables.Call(TEXTURE, "methodTheHostNoLongerHas", DESC, "compat/Helper", "help", DESC));
        MethodNode m = c.methods.get(0);
        assertEquals(true, Mc1201Migration.redirect(m, call(m), h, t));
        assertEquals("compat/Helper", call(m).owner);
        assertEquals(2, depthAtStore(c));
    }
}
