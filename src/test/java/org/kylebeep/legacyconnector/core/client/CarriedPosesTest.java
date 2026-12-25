package org.kylebeep.legacyconnector.core.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** A legacy handler's push, turn and move before a mob is drawn holds for the mob's model, and for nothing after it. */
class CarriedPosesTest {
    private static final double X = 3, Y = -1, Z = 5;

    private static PoseStack atEntity() {
        var stack = new PoseStack();
        stack.pushPose();
        stack.translate(X, Y, Z);
        return stack;
    }

    /** The sequence of a mod that lays a mob down: to the mob, turned about y and z, moved, and back. */
    private static void layDown(PoseStack legacy) {
        legacy.translate(X, Y, Z);
        legacy.mulPose(Axis.YP.rotationDegrees(90));
        legacy.mulPose(Axis.ZP.rotationDegrees(90));
        legacy.translate(0.5, -1.25, 0);
        legacy.translate(-X, -Y, -Z);
    }

    @Test
    void theModelIsDrawnThroughTheHandlersMatrix() {
        var stack = atEntity();
        var own = new Matrix4f(stack.last().pose());
        var legacy = new PoseStack();
        var before = CarriedPoses.Frame.of(legacy);
        layDown(legacy);
        Object mob = new Object();
        CarriedPoses.carry(mob, stack, before, CarriedPoses.Frame.of(legacy));

        // feet and head as GL had them: the handlers' matrix, then the mob's own place
        var feet = stack.last().pose().transformPosition(new Vector3f(0, 0, 0));
        var head = stack.last().pose().transformPosition(new Vector3f(0, 2, 0));
        assertEquals(feet.y, head.y, 1e-4F, "lies flat");
        assertEquals(2.0F, feet.distance(head), 1e-4F);
        assertEquals(Y + 0.5, feet.y, 1e-4);
        var up = stack.last().normal().transform(new Vector3f(0, 1, 0));
        assertEquals(0.0F, up.y, 1e-4F);

        CarriedPoses.drop(new Object()); // another mob's
        assertTrue(!own.equals(stack.last().pose(), 1e-5F));
        CarriedPoses.drop(mob);
        assertTrue(own.equals(stack.last().pose(), 1e-5F));
        CarriedPoses.drop(mob); // nothing is left to pop
        assertTrue(own.equals(stack.last().pose(), 1e-5F));
    }

    @Test
    void aFrameWithItsOwnOriginGivesTheSamePlace() {
        // third person: the legacy origin is not the camera, and the handler gets the mob's place from there
        var stack = atEntity();
        stack.scale(2, 2, 2); // another mod's scale stays
        var legacy = new PoseStack();
        legacy.translate(0, -1.62, 4);
        var before = CarriedPoses.Frame.of(legacy);
        legacy.translate(X, Y + 1.62, Z - 4);
        legacy.scale(0.5F, 0.5F, 0.5F);
        legacy.translate(-X, -Y - 1.62, -Z + 4);
        Object mob = new Object();
        CarriedPoses.carry(mob, stack, before, CarriedPoses.Frame.of(legacy));
        var head = stack.last().pose().transformPosition(new Vector3f(0, 1, 0));
        assertEquals(X, head.x, 1e-4);
        assertEquals(Y + 1, head.y, 1e-4);
        assertEquals(Z, head.z, 1e-4);
        CarriedPoses.drop(mob);
    }

    @Test
    void anUntouchedMatrixIsNotCarried() {
        var stack = atEntity();
        var top = stack.last();
        var frame = CarriedPoses.Frame.of(new PoseStack());
        CarriedPoses.carry(this, stack, frame, CarriedPoses.Frame.of(new PoseStack()));
        assertEquals(top, stack.last());
    }
}
