package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.objectweb.asm.Handle;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.InvokeDynamicInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** The types whose {@code codec()} was a {@code Codec} until 1.20.4 and is a {@code MapCodec} in 1.21.1, as a mod's own class and as a lambda; and {@code registerForHolder}. */
class CodecTypeRows1201Test implements Opcodes {
    private static final String CODEC = "()Lcom/mojang/serialization/Codec;";
    private static final String MAP_CODEC = "()Lcom/mojang/serialization/MapCodec;";

    private static ClassNode mod(MethodNode m, String... interfaces) {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "test/ModType";
        n.superName = "java/lang/Object";
        n.interfaces.addAll(java.util.List.of(interfaces));
        n.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(n);
        Mc1201Migration.apply(n, h);
        return n;
    }

    private static MethodNode codecMethod() {
        MethodNode m = new MethodNode(ACC_PUBLIC, "codec", CODEC, null, null);
        m.instructions.add(new InsnNode(ACONST_NULL));
        m.instructions.add(new InsnNode(ARETURN));
        return m;
    }

    private static boolean declares(ClassNode n, String name, String desc) {
        return n.methods.stream().anyMatch(m -> m.name.equals(name) && m.desc.equals(desc));
    }

    @ParameterizedTest
    @ValueSource(strings = {"net/minecraft/world/level/levelgen/structure/pools/StructurePoolElementType",
            "net/minecraft/world/level/levelgen/blockpredicates/BlockPredicateType", "net/minecraft/world/level/levelgen/heightproviders/HeightProviderType",
            "net/minecraft/util/valueproviders/IntProviderType", "net/minecraft/util/valueproviders/FloatProviderType",
            "net/minecraft/world/level/levelgen/structure/templatesystem/rule/blockentity/RuleBlockEntityModifierType"})
    void aModsOwnTypeAndALambdaAnswerAMapCodec(String type) {
        assertTrue(declares(mod(codecMethod(), type), "codec", MAP_CODEC), "class");
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "make", "()L" + type + ";", null, null);
        Handle factory = new Handle(H_INVOKESTATIC, "java/lang/invoke/LambdaMetafactory", "metafactory",
                "(Ljava/lang/invoke/MethodHandles$Lookup;Ljava/lang/String;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodType;Ljava/lang/invoke/MethodHandle;"
                        + "Ljava/lang/invoke/MethodType;)Ljava/lang/invoke/CallSite;", false);
        m.instructions.add(new InvokeDynamicInsnNode("codec", "()L" + type + ";", factory, Type.getMethodType(CODEC),
                new Handle(H_INVOKESTATIC, "test/ModType", "lambda", CODEC, false), Type.getMethodType(CODEC)));
        m.instructions.add(new InsnNode(ARETURN));
        mod(m);
        boolean helper = false;
        for (AbstractInsnNode in : m.instructions) helper |= in instanceof MethodInsnNode c && c.name.equals("codecTypeLambda");
        assertTrue(helper, "lambda");
    }

    @Test
    void aPositionSourceTypeGetsBothMethods() {
        ClassNode n = mod(codecMethod(), "net/minecraft/world/level/gameevent/PositionSourceType");
        assertTrue(declares(n, "codec", MAP_CODEC));
        assertTrue(declares(n, "streamCodec", "()Lnet/minecraft/network/codec/StreamCodec;"));
        assertTrue(n.interfaces.contains("org/kylebeep/legacyconnector/v1_20_1/migrate/LegacyPositionSourceType"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"ResourceLocation", "ResourceKey"})
    void registerForHolderGoesThroughTheLayer(String id) {
        String desc = "(Lnet/minecraft/core/Registry;Lnet/minecraft/resources/" + id + ";Ljava/lang/Object;)Lnet/minecraft/core/Holder$Reference;";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "make", "()Ljava/lang/Object;", null, null);
        for (int i = 0; i < 3; i++) m.instructions.add(new InsnNode(ACONST_NULL));
        m.instructions.add(new MethodInsnNode(INVOKESTATIC, "net/minecraft/core/Registry", "registerForHolder", desc, true));
        m.instructions.add(new InsnNode(ARETURN));
        mod(m);
        MethodInsnNode call = null;
        for (AbstractInsnNode in : m.instructions) if (in instanceof MethodInsnNode c && c.name.equals("registerForHolder")) call = c;
        assertEquals("org/kylebeep/legacyconnector/v1_20_1/migrate/MiscCompat", call.owner);
    }
}
