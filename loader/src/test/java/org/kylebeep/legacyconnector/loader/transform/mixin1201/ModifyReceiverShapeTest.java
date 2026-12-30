package org.kylebeep.legacyconnector.loader.transform.mixin1201;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicInterpreter;

/** MixinExtras' {@code @ModifyReceiver} of a call 1.21.1 reshaped (W rows): a wrapper of the new call asks the handler for the receiver. */
class ModifyReceiverShapeTest {
    private static final String CONSUMER = "com/mojang/blaze3d/vertex/VertexConsumer";
    private static final String PUT_OLD = "(Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/minecraft/client/renderer/block/model/BakedQuad;[FFFF[IIZ)V";
    private static final String TYPE = "net/minecraft/client/particle/ParticleRenderType";
    private static final String BEGIN_OLD = "(Lcom/mojang/blaze3d/vertex/BufferBuilder;Lnet/minecraft/client/renderer/texture/TextureManager;)V";
    private static final String BUILDER = "org/kylebeep/legacyconnector/v1_20_1/migrate/CompatBufferBuilder";

    /** A handler {@code R hook(R receiver, args...) { return receiver; }} of the old call. */
    private static MethodNode wrapped(String owner, String name, String oldDesc, String handlerArgs) throws Exception {
        ClassNode c = new ClassNode();
        c.version = Opcodes.V17;
        c.name = "mod/mixin/Hook";
        c.superName = "java/lang/Object";
        String desc = "(L" + owner + ";" + handlerArgs + ")L" + owner + ";";
        MethodNode handler = new MethodNode(Opcodes.ACC_PRIVATE, "hook", desc, null, null);
        handler.instructions.add(new VarInsnNode(Opcodes.ALOAD, 1));
        handler.instructions.add(new InsnNode(Opcodes.ARETURN));
        AnnotationNode at = new AnnotationNode("Lorg/spongepowered/asm/mixin/injection/At;");
        at.values = new ArrayList<>(List.of("value", "INVOKE", "target", "L" + owner + ";" + name + oldDesc));
        AnnotationNode injector = new AnnotationNode("Lcom/llamalad7/mixinextras/injector/ModifyReceiver;");
        injector.values = new ArrayList<>(List.of("method", new ArrayList<>(List.of("process")), "at", new ArrayList<>(List.of(at))));
        handler.visibleAnnotations = new ArrayList<>(List.of(injector));
        c.methods.add(handler);
        CallShape1201.Row row = TargetRemap.callShape(owner, name, oldDesc);
        assertNotNull(row, "no W row for " + name);
        assertTrue(CallShape1201.wrap(c, handler, injector, owner, oldDesc, row));
        MethodNode w = c.methods.get(1);
        w.maxStack = 32;
        new Analyzer<>(new BasicInterpreter()).analyze(c.name, w);
        return w;
    }

    @Test
    void theQuadColourThatTakesAnAlphaNow() throws Exception {
        MethodNode w = wrapped(CONSUMER, "putBulkData", PUT_OLD,
                "Lcom/mojang/blaze3d/vertex/PoseStack$Pose;Lnet/minecraft/client/renderer/block/model/BakedQuad;[FFFF[IIZ");
        Type[] args = Type.getArgumentTypes(w.desc);
        assertEquals(11, args.length);
        assertEquals(CONSUMER, Type.getReturnType(w.desc).getInternalName());
    }

    /** {@code begin} answers a builder now: a redirect or a wrap of the void call can't be built from the row and has to be reported, not left hanging. */
    @Test
    void aHookTheRowCannotAnswerIsNotPromised() {
        CallShape1201.Row begin = TargetRemap.callShape(TYPE, "begin", BEGIN_OLD), put = TargetRemap.callShape(CONSUMER, "putBulkData", PUT_OLD);
        assertTrue(CallShape1201.serves(CallShape1201.MODIFY_RECEIVER, BEGIN_OLD, begin));
        for (String injector : List.of(CallShape1201.REDIRECT, CallShape1201.WRAP_OPERATION)) {
            org.junit.jupiter.api.Assertions.assertFalse(CallShape1201.serves(injector, BEGIN_OLD, begin), injector);
            assertTrue(CallShape1201.serves(injector, PUT_OLD, put), injector);
        }
    }

    @Test
    void theParticleTypeThatBeginsOnTheTesselator() throws Exception {
        MethodNode w = wrapped(TYPE, "begin", BEGIN_OLD, "L" + BUILDER + ";Lnet/minecraft/client/renderer/texture/TextureManager;");
        assertEquals("(L" + TYPE + ";Lcom/mojang/blaze3d/vertex/Tesselator;Lnet/minecraft/client/renderer/texture/TextureManager;)L" + TYPE + ";", w.desc);
    }
}
