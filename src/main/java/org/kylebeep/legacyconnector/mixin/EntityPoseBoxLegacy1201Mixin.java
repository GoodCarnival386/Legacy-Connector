package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.phys.AABB;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyPoseBox;
import org.kylebeep.legacyconnector.v1_20_1.migrate.MemberGaps1201;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.20.1's {@code Entity.getBoundingBoxForPose(pose)}, put back for mods' hooks (E row: gravity mods turn the box); the player's check whether a pose fits
 * asks it again ({@link PlayerPoseBoxLegacy1201Mixin}). Applied before mods' mixins (priority).
 */
@Mixin(value = Entity.class, priority = 100)
public abstract class EntityPoseBoxLegacy1201Mixin implements LegacyPoseBox {
    protected AABB getBoundingBoxForPose(Pose pose) {
        return MemberGaps1201.boundingBoxForPose((Entity) (Object) this, pose);
    }

    @Override
    public AABB legacyconnector$boxForPose(Pose pose) {
        return this.getBoundingBoxForPose(pose);
    }
}
