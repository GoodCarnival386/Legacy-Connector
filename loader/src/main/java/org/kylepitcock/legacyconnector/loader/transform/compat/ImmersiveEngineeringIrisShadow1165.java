package org.kylepitcock.legacyconnector.loader.transform.compat;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Immersive Engineering 1.16.5 under an Iris shader pack. IE batches the windmill, watermill and bucket wheel into its own vertex buffers while block
 * entities render ({@code VertexBufferHolder.render} queues a job with the pose of that moment) and draws the queue from its own WorldRenderer mixin
 * after the main pass's block entities ({@code afterTERRendering()}). Iris renders block entities a second time in its shadow pass and then drains IE's
 * queue by calling the modern IE's {@code static afterTERRendering(RenderLevelStageEvent)} (Iris {@code MixinShadowRenderer}, looked up by name with
 * {@code MethodHandles.findStatic}); the 1.16.5 method takes no argument, so Iris logs "Failed to load IE compatibility?" and the shadow-pass jobs stay
 * queued until the main pass draws them with the shadow camera's pose (the parts are drawn as large streaks across the view, not where they stand).
 *
 * <p>The holder gets the overload Iris looks for, calling IE's own flush; IE's main-pass flush is unchanged. A class without the no-argument method,
 * or that already has the event overload, is left as it is.
 */
public final class ImmersiveEngineeringIrisShadow1165 implements Opcodes {
    static final String HOLDER = "blusunrize/immersiveengineering/client/utils/VertexBufferHolder";
    static final String FLUSH = "afterTERRendering";
    static final String EVENT_DESC = "(Lnet/neoforged/neoforge/client/event/RenderLevelStageEvent;)V";

    private ImmersiveEngineeringIrisShadow1165() {}

    public static int apply(ClassNode node) {
        if (!HOLDER.equals(node.name)) return 0;
        boolean plain = false;
        for (MethodNode m : node.methods) {
            if (!FLUSH.equals(m.name)) continue;
            if (EVENT_DESC.equals(m.desc)) return 0;
            if ("()V".equals(m.desc) && (m.access & ACC_STATIC) != 0) plain = true;
        }
        if (!plain) return 0;
        MethodNode bridge = new MethodNode(ACC_PUBLIC | ACC_STATIC, FLUSH, EVENT_DESC, null, null);
        bridge.instructions.add(new MethodInsnNode(INVOKESTATIC, HOLDER, FLUSH, "()V", false));
        bridge.instructions.add(new InsnNode(RETURN));
        bridge.maxStack = 0;
        bridge.maxLocals = 1;
        node.methods.add(bridge);
        return 1;
    }
}
