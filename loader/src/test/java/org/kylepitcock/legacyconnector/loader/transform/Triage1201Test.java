package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;
import org.objectweb.asm.tree.VarInsnNode;

/** 1.20.1 triage of the runtime failure classes: call rows that keep a load-path call of a translated mod from throwing. */
class Triage1201Test implements Opcodes {
    private static final String MIGRATE = "org/kylepitcock/legacyconnector/v1_20_1/migrate/";

    private static MethodNode run(MethodInsnNode call) {
        ClassNode c = new ClassNode();
        c.version = V17;
        c.access = ACC_PUBLIC;
        c.name = "test/Mod";
        c.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "go", "()V", null, null);
        c.methods.add(m);
        m.instructions.add(call);
        m.instructions.add(new InsnNode(RETURN));
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(c);
        Mc1201Migration.apply(c, h);
        return m;
    }

    private static MethodInsnNode last(MethodNode m) {
        MethodInsnNode out = null;
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c) out = c;
        return out;
    }

    @Test
    void entityDataSerializerRegistrationGoesToTheVanillaIdMap() {
        MethodInsnNode call = last(run(new MethodInsnNode(INVOKESTATIC, "net/minecraft/network/syncher/EntityDataSerializers", "registerSerializer",
                "(Lnet/minecraft/network/syncher/EntityDataSerializer;)V", false)));
        assertNotNull(call);
        assertEquals(MIGRATE + "MiscCompat", call.owner);
        assertEquals("registerEntityDataSerializer", call.name);
        assertEquals("(Lnet/minecraft/network/syncher/EntityDataSerializer;)V", call.desc);
    }

    private static final String IM = "Lcom/google/common/collect/ImmutableMap;";
    private static final String RM = "Lit/unimi/dsi/fastutil/objects/Reference2ObjectArrayMap;";
    private static final String MC = "Lcom/mojang/serialization/MapCodec;";

    @Test
    void customStateSuperCallConvertsItsValueMap() {
        ClassNode c = new ClassNode();
        c.version = V17;
        c.access = ACC_PUBLIC;
        c.name = "test/ModState";
        c.superName = "net/minecraft/world/level/block/state/BlockState";
        String old = "(Lnet/minecraft/world/level/block/Block;" + IM + MC + ")V";
        MethodNode init = new MethodNode(ACC_PUBLIC, "<init>", old, null, null);
        init.instructions.add(new VarInsnNode(ALOAD, 0));
        init.instructions.add(new VarInsnNode(ALOAD, 1));
        init.instructions.add(new VarInsnNode(ALOAD, 2));
        init.instructions.add(new VarInsnNode(ALOAD, 3));
        init.instructions.add(new MethodInsnNode(INVOKESPECIAL, c.superName, "<init>", old, false));
        init.instructions.add(new InsnNode(RETURN));
        init.maxLocals = 4;
        c.methods.add(init);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(c);
        Mc1201Migration.apply(c, h);
        MethodInsnNode superCall = null;
        boolean converted = false;
        for (AbstractInsnNode in : init.instructions) {
            if (in instanceof MethodInsnNode mi && mi.name.equals("<init>")) superCall = mi;
            if (in instanceof MethodInsnNode mi && mi.name.equals("stateValueMap")) converted = true;
        }
        assertNotNull(superCall);
        assertEquals("(Lnet/minecraft/world/level/block/Block;" + RM + MC + ")V", superCall.desc);
        assertTrue(converted);
        assertEquals(old, init.desc); // the mod's own constructor keeps its signature
    }

    @Test
    void stateFactoryMethodReferenceGetsAnAdapterThatCastsTheOwner() {
        ClassNode c = new ClassNode();
        c.version = V17;
        c.access = ACC_PUBLIC;
        c.name = "test/ModBlock";
        c.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "factory", "()Lnet/minecraft/world/level/block/state/StateDefinition$Factory;", null, null);
        Handle bsm = new Handle(H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory",
                "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;", false);
        String ctor = "(Lnet/minecraft/world/level/block/Block;" + IM + MC + ")V";
        m.instructions.add(new InvokeDynamicInsnNode("create", "()Lnet/minecraft/world/level/block/state/StateDefinition$Factory;", bsm,
                Type.getMethodType("(Ljava/lang/Object;" + IM + MC + ")Ljava/lang/Object;"),
                new Handle(H_NEWINVOKESPECIAL, "net/minecraft/world/level/block/state/BlockState", "<init>", ctor, false),
                Type.getMethodType("(Lnet/minecraft/world/level/block/Block;" + IM + MC + ")Lnet/minecraft/world/level/block/state/BlockState;")));
        m.instructions.add(new InsnNode(ARETURN));
        c.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(c);
        Mc1201Migration.apply(c, h);
        InvokeDynamicInsnNode indy = null;
        for (AbstractInsnNode in : m.instructions) if (in instanceof InvokeDynamicInsnNode d) indy = d;
        assertNotNull(indy);
        assertEquals("(Ljava/lang/Object;" + RM + MC + ")Ljava/lang/Object;", ((Type) indy.bsmArgs[0]).getDescriptor());
        Handle adapter = (Handle) indy.bsmArgs[1];
        assertEquals(c.name, adapter.getOwner());
        MethodNode a = c.methods.stream().filter(x -> x.name.equals(adapter.getName())).findFirst().orElseThrow();
        boolean castOwner = false;
        MethodInsnNode built = null;
        for (AbstractInsnNode in : a.instructions) {
            if (in instanceof TypeInsnNode t && t.getOpcode() == CHECKCAST && t.desc.equals("net/minecraft/world/level/block/Block")) castOwner = true;
            if (in instanceof MethodInsnNode mi && mi.name.equals("<init>")) built = mi;
        }
        assertTrue(castOwner, "the erased owner parameter is cast to the constructor's Block");
        assertNotNull(built);
        assertEquals("(Lnet/minecraft/world/level/block/Block;" + RM + MC + ")V", built.desc);
    }
}
