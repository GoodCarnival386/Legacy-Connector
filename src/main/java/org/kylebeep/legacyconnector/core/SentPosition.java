package org.kylebeep.legacyconnector.core;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/**
 * Where the server last said an entity is, which the client adds its small moves to: {@code serverPosX/Y/Z} up to 1.12.2, in 32nds of a block in 1.7.10
 * and 4096ths in 1.12.2, the base of the modern entity's position codec now.
 */
public final class SentPosition {
    private SentPosition() {}

    /** {@code axis}: 0 x, 1 y, 2 z; {@code unit}: the parts of a block it is counted in. */
    public static long get(Entity entity, int axis, int unit) {
        return (long) Math.floor(part(entity.getPositionCodec().getBase(), axis) * unit);
    }

    public static void set(Entity entity, int axis, int unit, long value) {
        Vec3 at = entity.getPositionCodec().getBase();
        double v = (double) value / unit;
        entity.syncPacketPositionCodec(axis == 0 ? v : at.x, axis == 1 ? v : at.y, axis == 2 ? v : at.z);
    }

    private static double part(Vec3 v, int axis) {
        return axis == 0 ? v.x : axis == 1 ? v.y : v.z;
    }
}
