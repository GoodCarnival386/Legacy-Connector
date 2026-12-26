package org.kylebeep.legacyconnector.v1_20_1.migrate;

import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.AABB;

/** Every entity: 1.20.1's protected {@code getBoundingBoxForPose(pose)}, put back for mods' hooks ({@code EntityPoseBoxLegacy1201Mixin}). */
public interface LegacyPoseBox {
    AABB legacyconnector$boxForPose(Pose pose);
}
