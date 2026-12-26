package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.joml.Matrix3f;
import org.junit.jupiter.api.Test;

/** When a slot item's copy fits another slot. */
class SlotStateTest {
    private static RenderContext.SlotState state(SlotLight light, float size, float angle, Matrix3f flat) {
        Matrix3f turned = new Matrix3f().scaling(size, -size, size).rotateY(angle);
        return new RenderContext.SlotState(null, light, SlotLight.OLD, false, turned, new Matrix3f().rotationY(angle), flat);
    }

    @Test
    void theSameItemInAnotherSlotUsesTheCopy() {
        assertTrue(state(SlotLight.BLOCK, 16.0F, 0.5F, null).sameView(state(SlotLight.BLOCK, 16.0F, 0.5F, null)));
        assertTrue(state(SlotLight.FLAT, 16.0F, 0.5F, new Matrix3f()).sameView(state(SlotLight.FLAT, 16.0F, 0.5F, new Matrix3f())));
    }

    @Test
    void anotherLightSizeOrAngleNeedsItsOwn() {
        RenderContext.SlotState one = state(SlotLight.BLOCK, 16.0F, 0.5F, null);
        assertFalse(one.sameView(state(SlotLight.FLAT, 16.0F, 0.5F, null)));
        assertFalse(one.sameView(state(SlotLight.BLOCK, 24.0F, 0.5F, null)));
        assertFalse(one.sameView(state(SlotLight.BLOCK, 16.0F, 0.6F, null)));
        assertFalse(one.sameView(state(SlotLight.BLOCK, 16.0F, 0.5F, new Matrix3f())));
    }
}
