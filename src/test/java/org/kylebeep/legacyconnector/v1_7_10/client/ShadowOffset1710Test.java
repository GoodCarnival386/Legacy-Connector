package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

class ShadowOffset1710Test {
    /** A block's part of a shadow lies where it lay when its source is taken at the block's height. */
    @Test
    void thePartStaysWhereItWas() {
        PoseStack stack = new PoseStack();
        stack.translate(3.0D, -1.5D, 2.0D);
        stack.scale(2.0F, 2.0F, 2.0F);
        double blockY = 149.0D, sourceY = 149.975D, floor = 149.0D;
        PoseStack.Pose pose = stack.last();
        Vector3f before = pose.pose().transformPosition(new Vector3f(0.25F, (float) (floor - sourceY), -0.5F));
        Vector3f after = ShadowOffset1710.fromBlock(pose, sourceY - blockY).pose().transformPosition(new Vector3f(0.25F, (float) (floor - blockY), -0.5F));
        assertTrue(before.equals(after, 1.0E-5F), before + " " + after);
        assertEquals(before, pose.pose().transformPosition(new Vector3f(0.25F, (float) (floor - sourceY), -0.5F)), "the entity's own pose is not changed");
    }
}
