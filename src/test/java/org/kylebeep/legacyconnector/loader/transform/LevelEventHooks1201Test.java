package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_20_1.migrate.MethodWraps1201;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;

/** Mods' hooks of the game's {@code levelEvent}: the handlers are run as they come out of the pass. */
public class LevelEventHooks1201Test implements Opcodes {
    private static final String INJECT = "Lorg/spongepowered/asm/mixin/injection/Inject;", WRAP = "Lcom/llamalad7/mixinextras/injector/wrapmethod/WrapMethod;";
    private static final String RENDERER = "net/minecraft/client/renderer/LevelRenderer", SERVER = "net/minecraft/server/level/ServerLevel";
    private static final String POS = "Lnet/minecraft/core/BlockPos;", PLAYER = "Lnet/minecraft/world/entity/player/Player;";
    private static final String INFO = "Lorg/spongepowered/asm/mixin/injection/callback/CallbackInfo;", OPERATION = "Lcom/llamalad7/mixinextras/injector/wrapoperation/Operation;";
    private static final int MOVED = 0x4C430000;

    /** What the last handler was given. */
    public static final List<Object> SEEN = new ArrayList<>();

    private static final List<String> NOTES = new ArrayList<>();

    public static void seen(int value) {
        SEEN.add(value);
    }

    private static MethodNode handler(String injector, String desc, String... methods) {
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "hook", desc, null, null);
        AnnotationNode a = new AnnotationNode(injector);
        a.values = new ArrayList<>(List.of("method", new ArrayList<Object>(List.of(methods))));
        m.visibleAnnotations = new ArrayList<>(List.of(a));
        int slot = 0;
        for (Type t : Type.getArgumentTypes(desc)) {
            if (t.getSort() == Type.INT) {
                m.instructions.add(new VarInsnNode(ILOAD, slot));
                m.instructions.add(new MethodInsnNode(INVOKESTATIC, Type.getInternalName(LevelEventHooks1201Test.class), "seen", "(I)V", false));
            }
            slot += t.getSize();
        }
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = slot;
        m.maxStack = 1;
        return m;
    }

    private static List<Object> run(String target, MethodNode m, int era, int changed, Object... args) throws Exception {
        ClassNode node = new ClassNode();
        node.version = V17;
        node.access = ACC_PUBLIC;
        node.name = "mod/Hooks";
        node.superName = "java/lang/Object";
        AnnotationNode mixin = new AnnotationNode(Mixin1201.MIXIN);
        mixin.values = new ArrayList<>(List.of("value", new ArrayList<Object>(List.of(Type.getObjectType(target)))));
        node.invisibleAnnotations = new ArrayList<>(List.of(mixin));
        node.methods.add(m);
        NOTES.clear();
        assertEquals(changed, LevelEventHooks1201.apply(node, era, NOTES));
        node.invisibleAnnotations = null;
        m.visibleAnnotations = null;
        m.invisibleParameterAnnotations = null;
        ClassWriter w = new ClassWriter(0);
        node.accept(w);
        Class<?> c = new ClassLoader(LevelEventHooks1201Test.class.getClassLoader()) {
            Class<?> define(byte[] b) {
                return defineClass("mod.Hooks", b, 0, b.length);
            }
        }.define(w.toByteArray());
        SEEN.clear();
        for (Method h : c.getDeclaredMethods()) h.invoke(null, args);
        return List.copyOf(SEEN);
    }

    @Test
    void aHookSeesTheNumbersOfItsVersion() throws Exception {
        String desc = "(" + PLAYER + "I" + POS + "I" + INFO + ")V";
        for (String level : new String[] {SERVER, "net/minecraft/client/multiplayer/ClientLevel"}) {
            // a stopped record: 1010 without a disc up to 1.19.2, 1011 in 1.20.1
            assertEquals(List.of(1010, 0), run(level, handler(INJECT, desc, "levelEvent"), 2, 1, null, 1011, null, 0, null));
            assertEquals(List.of(1011, 0), run(level, handler(INJECT, desc, "levelEvent"), 0, 1, null, 1011, null, 0, null));
            assertEquals(List.of(1011, 0), run(level, handler(INJECT, desc, "levelEvent" + "(" + PLAYER + "I" + POS + "I)V"), 1, 1, null, MOVED + 1011, null, 0, null));
        }
        assertEquals(List.of(2006, 0), run(RENDERER, handler(INJECT, "(I" + POS + "I" + INFO + ")V", "levelEvent"), 3, 1, 2006, null, 1, null));
    }

    /** Captured locals and further targets are no reason to lose the hook: the handler keeps its shape. */
    @Test
    void localsAndOtherTargetsStay() throws Exception {
        String locals = "(I" + POS + "I" + INFO + "Lnet/minecraft/util/RandomSource;)V";
        assertEquals(List.of(1010, 0), run(RENDERER, handler(INJECT, locals, "levelEvent"), 1, 1, 1011, null, 0, null, null));
        assertEquals(List.of(), run(SERVER, handler(INJECT, "(" + INFO + ")V", "levelEvent", "tick"), 1, 0, new Object[] {null}));
        assertEquals(List.of(1011, 0), run(SERVER, handler(INJECT, "(" + PLAYER + "I" + POS + "I" + INFO + ")V", "globalLevelEvent"), 1, 0, null, 1011, null, 0, null));
    }

    @SuppressWarnings("unchecked")
    @Test
    void anArgumentTakenByItself() throws Exception {
        MethodNode m = handler(INJECT, "(" + INFO + "I)V", "levelEvent");
        AnnotationNode local = new AnnotationNode("Lcom/llamalad7/mixinextras/sugar/Local;");
        local.values = new ArrayList<>(List.of("argsOnly", true, "ordinal", 0));
        m.invisibleParameterAnnotations = new List[] {null, List.of(local)};
        assertEquals(List.of(1010), run(SERVER, m, 1, 1, null, 1011));
    }

    @SuppressWarnings("unchecked")
    private static MethodNode local(String type, String[] methods, Object... values) {
        MethodNode m = handler(INJECT, "(" + INFO + type + ")V", methods);
        AnnotationNode local = new AnnotationNode("Lcom/llamalad7/mixinextras/sugar/Local;");
        local.values = new ArrayList<>(List.of(values));
        m.invisibleParameterAnnotations = new List[] {null, List.of(local)};
        return m;
    }

    /** By the variable's index (the levels' method has the player before the number), or by the ordinal among all variables. */
    @Test
    void theOtherWaysToNameTheNumber() throws Exception {
        String[] event = {"levelEvent"};
        assertEquals(List.of(1010), run(SERVER, local("I", event, "argsOnly", true, "index", 2), 1, 1, null, 1011));
        assertEquals(List.of(1010), run(RENDERER, local("I", event, "index", 1), 1, 1, null, 1011));
        assertEquals(List.of(1010), run(SERVER, local("I", event, "ordinal", 0), 1, 1, null, 1011));
        assertEquals(List.of(1011), run(RENDERER, local("I", event, "index", 5), 1, 0, null, 1011));
        assertEquals(List.of(), NOTES, "a variable of the body");
    }

    /** What keeps the game's value is reported. */
    @Test
    void aNumberThatStaysTheGamesIsReported() throws Exception {
        String ref = "Lcom/llamalad7/mixinextras/sugar/ref/LocalIntRef;";
        run(SERVER, local(ref, new String[] {"levelEvent"}, "argsOnly", true, "ordinal", 0), 1, 0, null, null);
        assertEquals(1, NOTES.size());
        assertEquals(List.of(1011), run(SERVER, local("I", new String[] {"levelEvent"}, "name", "type"), 1, 0, null, 1011));
        assertEquals(1, NOTES.size());
        assertEquals(List.of(1011), run(SERVER, local("I", new String[] {"levelEvent", "tickChunk"}, "ordinal", 0), 1, 0, null, 1011));
        assertEquals(1, NOTES.size());
        assertEquals(List.of(0), run(SERVER, local("I", new String[] {"levelEvent"}, "ordinal", 1), 1, 0, null, 0));
        assertEquals(1, NOTES.size());
    }

    /** The operation of a wrapped call has the receiver first; the packet's has the number first and a flag last. */
    @Test
    void theOperationOfAWrappedCallGetsTheGamesNumbers() {
        List<Object[]> called = new ArrayList<>();
        Operation<Object> game = args -> {
            called.add(args);
            return null;
        };
        MethodWraps1201.levelEventCall(game, 2, 1).call("level", null, 1005, null, 0);
        assertArrayEquals(new Object[] {"level", null, MOVED + 1005, null, 0}, called.get(0));
        MethodWraps1201.levelEventCall(game, 0, 1).call(1005, null, 0, false);
        assertArrayEquals(new Object[] {MOVED + 1005, null, 0, false}, called.get(1));
    }

    /** What a method wrapper hands on is the game's again, changed or not. */
    @Test
    void aMethodWrapperHandsOnTheGamesNumbers() throws Exception {
        MethodNode m = handler(WRAP, "(I" + POS + "I" + OPERATION + ")V", "levelEvent");
        m.instructions.remove(m.instructions.getLast());
        m.instructions.add(new VarInsnNode(ALOAD, 3));
        m.instructions.add(new MethodInsnNode(INVOKESTATIC, Type.getInternalName(LevelEventHooks1201Test.class), "handOn", "(" + OPERATION + ")V", false));
        m.instructions.add(new InsnNode(RETURN));
        List<Object[]> called = new ArrayList<>();
        Operation<Object> game = args -> {
            called.add(args);
            return null;
        };
        assertEquals(List.of(1010, 0), run(RENDERER, m, 2, 1, 1011, null, 0, game));
        assertArrayEquals(new Object[] {MOVED + 1005, null, 0}, called.get(0));
        assertArrayEquals(new Object[] {1009, null, 0}, called.get(1));
        MethodWraps1201.levelEvent(game, 1).call(null, 1009, null, 1);
        assertArrayEquals(new Object[] {null, 1009, null, 1}, called.get(2));
    }

    public static void handOn(Operation<Object> original) {
        original.call(1005, null, 0);
        original.call(1009, null, -1);
    }
}
