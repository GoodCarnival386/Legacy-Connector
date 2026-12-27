package org.kylebeep.legacyconnector.client;

import java.util.EnumSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.core.Direction;

/**
 * The modern cube of a legacy model box. A box without thickness has two faces in one plane, usually with different pictures, and a living entity draws both
 * (1.7.10 to 1.12.2 switched culling off for it): which one won changed from pixel to pixel, so a flat figure showed its front and its back mixed as a
 * dither. The two faces stand apart by a hair here, each on the side it looks to, so the one turned to the viewer covers the other one and still shows it
 * where it is see-through itself (a wing painted on one side only).
 */
public final class FlatBoxes {
    /** How far each of the two faces stands out, in model units (1/16 block); overlays that mods put on a flat part are 0.01 or more in front of it. */
    static final float APART = 1.0F / 256.0F;

    private FlatBoxes() {}

    public static ModelPart.Cube cube(int u, int v, float x, float y, float z, int w, int h, int d, float grow, boolean mirror, float textureWidth, float textureHeight) {
        Direction.Axis axis = grow == 0.0F ? flatAxis(w, h, d) : null;
        if (axis == null) {
            return new ModelPart.Cube(u, v, x, y, z, w, h, d, grow, grow, grow, mirror, textureWidth, textureHeight, EnumSet.allOf(Direction.class));
        }
        // the four faces around the edge have no area in the old game: left out, they would be a hair wide
        EnumSet<Direction> faces = EnumSet.noneOf(Direction.class);
        for (Direction side : Direction.values()) if (side.getAxis() == axis) faces.add(side);
        return new ModelPart.Cube(u, v, x, y, z, w, h, d, axis == Direction.Axis.X ? APART : 0.0F, axis == Direction.Axis.Y ? APART : 0.0F,
                axis == Direction.Axis.Z ? APART : 0.0F, mirror, textureWidth, textureHeight, faces);
    }

    /** The one axis along which a box of this size has no thickness; null for a full box, and for a line or a point, which shows nothing anyway. */
    static Direction.Axis flatAxis(int w, int h, int d) {
        int flat = (w == 0 ? 1 : 0) + (h == 0 ? 1 : 0) + (d == 0 ? 1 : 0);
        if (flat != 1) return null;
        return w == 0 ? Direction.Axis.X : h == 0 ? Direction.Axis.Y : Direction.Axis.Z;
    }
}
