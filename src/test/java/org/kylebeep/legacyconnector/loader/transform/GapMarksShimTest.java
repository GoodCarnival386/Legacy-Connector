package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.degraded.GapSubject;
import org.kylebeep.legacyconnector.core.degraded.Gaps;
import org.kylebeep.legacyconnector.core.degraded.Reach;
import org.kylebeep.legacyconnector.loader.shim.ClassInfo;
import org.kylebeep.legacyconnector.loader.shim.ShimIndex;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;

/** The marks in mods that run on the shim. */
class GapMarksShimTest {
    private static final String BLOCK = "legacyconnector/v0/Block";

    private static GapMarksShim marks() {
        ClassInfo block = new ClassInfo(BLOCK, "java/lang/Object", List.of(), Opcodes.ACC_PUBLIC);
        block.methods.put("onBlockActivated(I)Z", Opcodes.ACC_PUBLIC);
        block.methods.put("breakBlock()V", Opcodes.ACC_PUBLIC | Opcodes.ACC_FINAL);
        block.methods.put("getIcon()V", Opcodes.ACC_PUBLIC);
        return new GapMarksShim(new Hierarchy(new ShimIndex(Map.of(BLOCK, block)), null), "m", java.util.Set.of());
    }

    private static MethodNode method(ClassNode c, String name, String desc) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, name, desc, null, null);
        m.instructions.add(new InsnNode(Opcodes.RETURN));
        c.methods.add(m);
        return m;
    }

    @Test
    void theJudgedOverridesAndListenersAreMarkedAndNothingElse() {
        ClassNode c = new ClassNode();
        c.version = Opcodes.V1_6;
        c.name = "mod/Lamp";
        c.superName = BLOCK;
        MethodNode used = method(c, "onBlockActivated", "(I)Z");
        MethodNode listener = method(c, "heard", "(Lmod/Event;)V");
        listener.visibleAnnotations = List.of(new AnnotationNode("Llegacyconnector/v0/SubscribeEvent;"));
        List<MethodNode> others = List.of(method(c, "breakBlock", "()V"), method(c, "getIcon", "()V"), method(c, "onBlockActivated", "(J)Z"));
        GapMarksShim marks = marks();
        marks.apply(c);
        assertEquals(3, used.instructions.size());
        assertEquals(1, used.maxStack);
        assertEquals(3, listener.instructions.size());
        for (MethodNode m : others) assertEquals(1, m.instructions.size(), m.name + m.desc);
        assertEquals("mod/Lamp\tonBlockActivated\t(I)Z\toverride\t" + BLOCK + "\tm\nmod/Lamp\theard\t(Lmod/Event;)V\tlistener\tmod/Event\tm\n",
                marks.manifest());
    }

    @Test
    void theRuntimeReadsTheFlagTheMarkSets() {
        String key = "mod/Lamp#onBlockActivated(I)Z";
        Reach.h(GapMarksShim.flag(key));
        assertTrue(Reach.reached(key));
        assertFalse(Reach.reached("mod/Lamp#breakBlock()V"));
    }

    @Test
    void everyMarkedNameIsJudged() {
        assertTrue(Gaps.methodNames().containsAll(GapMarksShim.NAMES));
    }

    @Test
    void theModsClassBehindAHostIsTheSubject() {
        GapSubject host = () -> "the mod's object";
        assertEquals(String.class, GapSubject.classOf(host));
        GapSubject empty = () -> null;
        assertEquals(empty.getClass(), GapSubject.classOf(empty));
        assertEquals(Integer.class, GapSubject.classOf(1));
    }
}
