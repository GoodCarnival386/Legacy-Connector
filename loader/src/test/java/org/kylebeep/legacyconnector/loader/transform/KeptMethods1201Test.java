package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.FieldNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * A mixin method that replaces one of the game's and touches a shadow 1.21.1 no longer has. A mixin of the 1.16.5 world replaced {@code clip} and shadowed the
 * world's logger; the method answered null, so every look and every projectile's path was null for all mods.
 */
class KeptMethods1201Test {
    private static final String LEVEL = "net/minecraft/world/level/Level";
    private static final String CLIP = "(Lnet/minecraft/world/level/ClipContext;)Lnet/minecraft/world/phys/BlockHitResult;";
    private static final String LOG4J = "Lorg/apache/logging/log4j/Logger;";

    private final List<String> notes = new ArrayList<>();

    private static ClassNode mixin(int access, String field, String desc) {
        ClassNode node = new ClassNode();
        node.name = "mod/mixins/LevelMixin";
        node.superName = "java/lang/Object";
        FieldNode shadow = new FieldNode(access, field, desc, null, null);
        shadow.visibleAnnotations = new ArrayList<>(List.of(new AnnotationNode("Lorg/spongepowered/asm/mixin/Shadow;")));
        node.fields.add(shadow);
        return node;
    }

    /** A method that reads the shadow, drops it and answers null from a call of the mod's own. */
    private static MethodNode reader(ClassNode node, String name, String desc) {
        FieldNode f = node.fields.get(0);
        boolean isStatic = (f.access & Opcodes.ACC_STATIC) != 0;
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, name, desc, null, null);
        if (!isStatic) m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 0));
        m.instructions.add(new FieldInsnNode(isStatic ? Opcodes.GETSTATIC : Opcodes.GETFIELD, node.name, f.name, f.desc));
        m.instructions.add(new InsnNode(Opcodes.POP));
        m.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        m.instructions.add(new MethodInsnNode(Opcodes.INVOKESTATIC, "mod/Own", "clip", CLIP, false));
        m.instructions.add(new InsnNode(Opcodes.ARETURN));
        node.methods.add(m);
        return m;
    }

    private int run(ClassNode node) {
        assertNotNull(McMembers1201.get(LEVEL));
        return Mixin1201.removeUnusedMissingShadows(node, List.of(LEVEL), new Mc1201Hierarchy(), notes, Mc1201Tables.forSource("1.16.5"));
    }

    private static List<Integer> opcodes(MethodNode m) {
        List<Integer> out = new ArrayList<>();
        for (AbstractInsnNode in : m.instructions) out.add(in.getOpcode());
        return out;
    }

    @Test
    void aMethodThatOnlyLoggedKeepsItsCode() {
        ClassNode node = mixin(Opcodes.ACC_PROTECTED | Opcodes.ACC_STATIC, "LOGGER", LOG4J);
        MethodNode clip = reader(node, "clip", CLIP);
        assertEquals(1, run(node));
        assertTrue(node.fields.isEmpty(), "Mixin refuses a shadow the target lacks");
        assertTrue(node.methods.contains(clip));
        assertEquals(List.of(Opcodes.LDC, Opcodes.INVOKESTATIC, Opcodes.POP, Opcodes.ALOAD, Opcodes.INVOKESTATIC, Opcodes.ARETURN), opcodes(clip));
        assertEquals("net.minecraft.world.level.Level", ((LdcInsnNode) clip.instructions.get(0)).cst);
        MethodInsnNode made = (MethodInsnNode) clip.instructions.get(1);
        assertEquals("org/apache/logging/log4j/LogManager.getLogger(Ljava/lang/String;)" + LOG4J, made.owner + "." + made.name + made.desc);
    }

    @Test
    void aLoggerOfTheInstanceLeavesNoReceiverBehind() {
        ClassNode node = mixin(Opcodes.ACC_PROTECTED, "log", "Lorg/slf4j/Logger;");
        MethodNode clip = reader(node, "clip", CLIP);
        assertEquals(1, run(node));
        assertEquals(List.of(Opcodes.ALOAD, Opcodes.POP, Opcodes.LDC, Opcodes.INVOKESTATIC, Opcodes.POP, Opcodes.ALOAD, Opcodes.INVOKESTATIC, Opcodes.ARETURN), opcodes(clip));
    }

    /** The window is a class of the game outside net/minecraft: its log4j logger became slf4j's, and Mixin dropped the whole mixin over it (Cubes Without Borders 1.16.5). */
    @Test
    void theGamesClassesInOtherPackagesAreRepairedToo() {
        String window = "com/mojang/blaze3d/platform/Window";
        assertTrue(McMembers1201.get(window).fields().contains("LOGGER:Lorg/slf4j/Logger;"), "1.21.1's window keeps a logger of the other library");
        ClassNode node = mixin(Opcodes.ACC_PRIVATE | Opcodes.ACC_STATIC, "LOGGER", LOG4J);
        MethodNode own = reader(node, "modsOwnLook", CLIP);
        assertEquals(1, Mixin1201.removeUnusedMissingShadows(node, List.of(window), new Mc1201Hierarchy(), notes, Mc1201Tables.forSource("1.16.5")));
        assertTrue(node.fields.isEmpty());
        assertEquals("com.mojang.blaze3d.platform.Window", ((LdcInsnNode) own.instructions.get(0)).cst);
        assertTrue(Mixin1201.ofTheGame("com/mojang/math/Axis"));
        assertFalse(Mixin1201.ofTheGame("com/mojang/serialization/Codec"), "a library of the game's maker");
    }

    /** Every factory of the table has the method the calls name. */
    @Test
    void theFactoriesExist() throws Exception {
        assertNotNull(org.apache.logging.log4j.LogManager.class.getMethod("getLogger", String.class));
        assertNotNull(org.slf4j.LoggerFactory.class.getMethod("getLogger", String.class));
        assertNotNull(java.util.logging.Logger.class.getMethod("getLogger", String.class));
    }

    @Test
    void aReplacedGameMethodGivesWayToTheGamesOwn() {
        ClassNode node = mixin(Opcodes.ACC_PROTECTED, "goneFromTheLevel", "I");
        MethodNode clip = reader(node, "clip", CLIP);          // BlockGetter's, inherited by the level
        MethodNode own = reader(node, "modsOwnLook", CLIP);    // of an interface of the mod's
        assertEquals(1, run(node));
        assertFalse(node.methods.contains(clip), "a copy that answers null would replace the game's");
        assertTrue(node.methods.contains(own));
        assertEquals(List.of(Opcodes.ACONST_NULL, Opcodes.ARETURN), opcodes(own), "nobody else has this one, so it answers a default");
        assertTrue(notes.stream().anyMatch(n -> n.contains("method clip" + CLIP + " removed") && n.contains("the game's own method stays")), notes.toString());
        assertTrue(notes.stream().anyMatch(n -> n.contains("method modsOwnLook answers a default")), notes.toString());
    }
}
