package org.kylepitcock.legacyconnector.util;

import net.minecraft.world.level.block.Block;

/**
 * Smooth lighting of a face that leaves its block's cell (the upper half of a model two blocks tall). The game weighs the light of the cell's four corners
 * by the face's bounds; above 1 the weights extrapolate: a machine standing on the ground got a brightness of 1.4 at its top, and a colour above 255
 * wraps round to nearly black. 1.7.10 and Beta cut the colour off at 255, and Forge 1.8 to 1.12.2 lit models with a renderer of its own that did not
 * extrapolate. For blocks of those versions the bounds stay within the cell, so the part outside has the light of the cell's nearest edge.
 */
public final class FaceLightShape {
    private FaceLightShape() {}

    /** {@code shape}: the bounds by {@code Direction.get3DDataValue()}, then the same from the opposite side (1 - bound). */
    public static void contain(Block block, float[] shape) {
        if (leavesCell(shape) && hosted(block)) clamp(shape);
    }

    static boolean leavesCell(float[] shape) {
        for (int i = 0; i < 6; i++) if (shape[i] < 0.0F || shape[i] > 1.0F) return true;
        return false;
    }

    static void clamp(float[] shape) {
        for (int i = 0; i < 6; i++) {
            shape[i] = Math.clamp(shape[i], 0.0F, 1.0F);
            shape[i + 6] = 1.0F - shape[i];
        }
    }

    private static boolean hosted(Block block) {
        return block instanceof org.kylepitcock.legacyconnector.v1_12_2.adapter.Legacy1122BlockHostBase
                || block instanceof org.kylepitcock.legacyconnector.v1_7_10.adapter.LegacyBlockHostBase
                || block instanceof org.kylepitcock.legacyconnector.vb1_7_3.LegacyB173Block;
    }
}
