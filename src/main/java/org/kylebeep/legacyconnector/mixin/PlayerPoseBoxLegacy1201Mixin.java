package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyPoseBox;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Whether a player fits in a pose is asked of the box {@code getBoundingBoxForPose} answers, as in 1.20.1 ({@link EntityPoseBoxLegacy1201Mixin}). */
@Mixin(Player.class)
public abstract class PlayerPoseBoxLegacy1201Mixin {
    @ModifyExpressionValue(method = "canPlayerFitWithinBlocksAndEntitiesWhen", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/EntityDimensions;makeBoundingBox(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/AABB;"), require = 0)
    private AABB legacyconnector$boxOfPose(AABB box, Pose pose) {
        return ((LegacyPoseBox) this).legacyconnector$boxForPose(pose);
    }
}
