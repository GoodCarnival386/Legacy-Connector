package org.kylebeep.legacyconnector.v1_15_2.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.mojang.blaze3d.vertex.PoseStack;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

/** Shadowed text of a 1.13 to 1.15 screen: letters and shadow at one depth, so that a mark laid over a text box's words covers both. */
class LevelText1152Test {
    /** A step of a screen's depth buffer: 24 bits over a depth of 20000. */
    private static final float STEP = 20000.0F / (1 << 24);

    private static Vector3f at(PoseStack pose, float z) {
        return pose.last().pose().transformPosition(new Vector3f(10, 20, z));
    }

    @Test
    void lettersLieInTheShadowsDepth() {
        PoseStack pose = new PoseStack();
        pose.translate(5, 6, 300);
        pose.scale(2, 2, 1);
        PoseStack level = Gui1152.level(pose);
        assertEquals(at(pose, 0), at(level, 0));
        assertEquals(at(level, 0).z, at(level, 0.03F).z, STEP);
        assertEquals(300.03F, at(pose, 0.03F).z, 1e-3F, "the caller's matrix stays as it was");
    }

    @Test
    void tiltedTextKeepsTheStep() {
        PoseStack pose = new PoseStack();
        pose.mulPose(com.mojang.math.Axis.YP.rotationDegrees(30));
        assertSame(pose, Gui1152.level(pose));
    }
}
