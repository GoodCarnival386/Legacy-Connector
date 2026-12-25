package org.kylebeep.legacyconnector.core.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayDeque;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/**
 * What a legacy {@code RenderLivingEvent.Pre} handler did to the GL matrix (pushed, then turned, moved or scaled) held for the model drawn after it, until
 * the mod's {@code Post} handler popped it: a villager laid down, a shrunk mob. The matrix the handlers left goes onto the modern pose stack between the
 * two events. Render thread only.
 */
public final class CarriedPoses {
    /** The matrix of a legacy frame at one moment. */
    public record Frame(Matrix4f pose, Matrix3f normal) {
        public static Frame of(PoseStack stack) {
            return new Frame(new Matrix4f(stack.last().pose()), new Matrix3f(stack.last().normal()));
        }
    }

    private record Carried(Object entity, PoseStack stack) {}

    private static final ArrayDeque<Carried> OPEN = new ArrayDeque<>();

    private CarriedPoses() {}

    /**
     * Pushes onto the entity's pose stack what the handlers changed between {@code before} and {@code left} (both in the legacy frame, whose origin is
     * the camera); nothing when they changed nothing.
     */
    public static void carry(Object entity, PoseStack stack, Frame before, Frame left) {
        if (left.pose().equals(before.pose(), 1e-5F)) return;
        var pose = new Matrix4f(left.pose()).mul(new Matrix4f(before.pose()).invert()).mul(stack.last().pose());
        var normal = new Matrix3f(left.normal()).mul(new Matrix3f(before.normal()).invert()).mul(stack.last().normal());
        stack.pushPose();
        stack.last().pose().set(pose);
        stack.last().normal().set(normal);
        OPEN.push(new Carried(entity, stack));
    }

    /** The entity's model is drawn, or its draw was cancelled after all: its pose stack is as it was before {@link #carry}. */
    public static void drop(Object entity) {
        var top = OPEN.peek();
        if (top == null || top.entity() != entity) return;
        OPEN.pop();
        top.stack().popPose();
    }
}
