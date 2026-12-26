package org.kylebeep.legacyconnector.core.client;

import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.core.Direction;

/** The order of a baked face's corners, for faces an old mod made itself. */
public final class FaceCorners {
    private FaceCorners() {}

    /**
     * The same face starting at the corner a face of a modern model starts at. The modern pipeline hands the four corner shades of a smoothly lit
     * face out by the corners' order, not by where they are. Old versions did not: up to 1.7.10 (Beta too) the block renderer lit the corners it
     * drew, and starts its top, north, west and east faces at another corner; Forge's own light pipeline of 1.8 to 1.14.4 (on by default there, off
     * from 1.15.2 on) looked the shade up by each corner's place. Such a face came out with its shading turned by a quarter or a half. The first
     * corner also says along which diagonal the face is cut into triangles: two layers in one plane cut differently flicker.
     *
     * <p>The way round is never changed (that is the side a face is seen from): a face that runs the other way, and one that does not lie along an
     * axis, stay as they are.
     *
     * @param data the four corners in the block format (8 ints each), not changed
     */
    public static int[] inModernOrder(int[] data, Direction dir) {
        var face = FaceInfo.fromFacing(dir);
        int first = corner(data, face.getVertexInfo(0));
        if (first < 0) return data;
        for (int i = 1; i < 4; i++) if (corner(data, face.getVertexInfo(i)) != (first + i) % 4) return data;
        if (first == 0) return data;
        int[] turned = new int[data.length];
        for (int i = 0; i < 4; i++) System.arraycopy(data, (first + i) % 4 * 8, turned, i * 8, 8);
        return turned;
    }

    /** Which of the four corners lies where {@code at} says, within the face's own extent; -1 for none. */
    private static int corner(int[] data, FaceInfo.VertexInfo at) {
        int[] sides = {at.xFace, at.yFace, at.zFace};
        for (int i = 0; i < 4; i++) {
            boolean here = true;
            for (int axis = 0; axis < 3 && here; axis++) {
                float own = Float.intBitsToFloat(data[i * 8 + axis]), min = own, max = own;
                for (int k = 0; k < 4; k++) {
                    float other = Float.intBitsToFloat(data[k * 8 + axis]);
                    min = Math.min(min, other);
                    max = Math.max(max, other);
                }
                boolean high = Direction.from3DDataValue(sides[axis]).getAxisDirection() == Direction.AxisDirection.POSITIVE;
                here = Math.abs(own - (high ? max : min)) < 1.0E-4F;
            }
            if (here) return i;
        }
        return -1;
    }
}
