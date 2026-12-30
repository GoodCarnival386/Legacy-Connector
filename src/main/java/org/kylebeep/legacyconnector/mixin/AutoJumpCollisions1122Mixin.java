package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.kylebeep.legacyconnector.v1_12_2.bridge.CollisionBoxes1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** 1.12.2's auto-jump asked {@code World.getCollisionBoxes} what the player would jump onto. */
@Mixin(LocalPlayer.class)
public abstract class AutoJumpCollisions1122Mixin {
    @WrapOperation(method = "updateAutoJump", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;getCollisions(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/lang/Iterable;"),
            require = 0)
    private Iterable<VoxelShape> legacyconnector$jump1122(Level level, Entity entity, AABB box, Operation<Iterable<VoxelShape>> original) {
        return CollisionBoxes1122.collisions(entity, box, () -> original.call(level, entity, box));
    }
}
