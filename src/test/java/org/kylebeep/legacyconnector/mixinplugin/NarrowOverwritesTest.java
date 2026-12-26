package org.kylebeep.legacyconnector.mixinplugin;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;
import org.spongepowered.asm.util.Bytecode;

/** An access transformer made a private method of the game protected, and a mixin overwrites it as private. */
class NarrowOverwritesTest {
    private static final int PRIVATE = Opcodes.ACC_PRIVATE, PROTECTED = Opcodes.ACC_PROTECTED, PUBLIC = Opcodes.ACC_PUBLIC;

    /** The condition of Mixin's {@code conformVisibility}, with its own ranks. */
    private static boolean refused(MethodNode target, MethodNode overwrite) {
        return Bytecode.getVisibility(overwrite).ordinal() < Bytecode.getVisibility(target).ordinal();
    }

    @Test
    void theOverwriteIsTakenAndTheOldModKeepsItsAccess() {
        ClassNode fluid = type(method(PROTECTED | Opcodes.ACC_FINAL, "pass"));
        ClassNode mixin = type(overwrite(PRIVATE, "pass"));
        assertTrue(refused(fluid.methods.get(0), mixin.methods.get(0)), "what stopped the game");
        NarrowOverwrites narrow = new NarrowOverwrites();
        narrow.prepare(fluid, List.of(mixin));
        assertTrue(!refused(fluid.methods.get(0), mixin.methods.get(0)));
        assertEquals(PRIVATE | Opcodes.ACC_FINAL, fluid.methods.get(0).access);
        fluid.methods.set(0, method(PRIVATE, "pass")); // Mixin puts the overwrite in the method's place
        narrow.restore(fluid);
        assertEquals(PROTECTED, fluid.methods.get(0).access);
    }

    @Test
    void anythingElseKeepsItsAccess() {
        ClassNode fluid = type(method(PROTECTED, "shadow"), method(PRIVATE, "same"), method(PROTECTED, "wider"));
        NarrowOverwrites narrow = new NarrowOverwrites();
        MethodNode shadow = method(PRIVATE, "shadow");
        shadow.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        narrow.prepare(fluid, List.of(type(shadow, overwrite(PRIVATE, "same"), overwrite(PUBLIC, "wider"))));
        assertEquals(List.of(PROTECTED, PRIVATE, PROTECTED), fluid.methods.stream().map(m -> m.access).toList());
        fluid.methods.set(2, method(PUBLIC, "wider"));
        narrow.restore(fluid);
        assertEquals(List.of(PROTECTED, PRIVATE, PUBLIC), fluid.methods.stream().map(m -> m.access).toList());
    }

    /** Mixin merges a method of the same name and shape over the target without {@code @Overwrite}, and refuses a narrower one just the same. */
    @Test
    void aMergedMethodCountsToo() {
        ClassNode fluid = type(method(PROTECTED, "pass"));
        NarrowOverwrites narrow = new NarrowOverwrites();
        narrow.prepare(fluid, List.of(type(method(PRIVATE, "pass"))));
        assertEquals(PRIVATE, fluid.methods.get(0).access);
        narrow.restore(fluid);
        assertEquals(PROTECTED, fluid.methods.get(0).access);
    }

    /** Two overwrites of different width: the narrowest counts while they apply, the access from before is the one put back. */
    @Test
    void theNarrowestOfTwo() {
        ClassNode fluid = type(method(PUBLIC, "pass"));
        NarrowOverwrites narrow = new NarrowOverwrites();
        narrow.prepare(fluid, List.of(type(overwrite(PROTECTED, "pass")), type(overwrite(PRIVATE, "pass"))));
        assertEquals(PRIVATE, fluid.methods.get(0).access);
        narrow.restore(fluid);
        assertEquals(PUBLIC, fluid.methods.get(0).access);
    }

    @Test
    void theRanksAreMixins() {
        for (int access : new int[] {PRIVATE, PROTECTED, 0, PUBLIC}) {
            assertEquals(Bytecode.getVisibility(method(access, "any")).ordinal(), NarrowOverwrites.rank(access));
        }
    }

    private static ClassNode type(MethodNode... methods) {
        ClassNode c = new ClassNode();
        c.name = "game/Fluid";
        c.methods = new ArrayList<>(List.of(methods));
        return c;
    }

    private static MethodNode method(int access, String name) {
        return new MethodNode(access, name, "()Z", null, null);
    }

    private static MethodNode overwrite(int access, String name) {
        MethodNode m = method(access, name);
        m.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Overwrite;")));
        return m;
    }
}
