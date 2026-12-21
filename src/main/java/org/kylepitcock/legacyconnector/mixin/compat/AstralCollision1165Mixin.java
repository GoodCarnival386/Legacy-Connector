package org.kylepitcock.legacyconnector.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.kylepitcock.legacyconnector.v1_16_5.compat.AstralCollision1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * MOD COMPAT (Astral Sorcery 1.16.5): the successors of its two collision coremods' places, see {@link AstralCollision1165}.
 */
@Mixin(Entity.class)
public abstract class AstralCollision1165Mixin {
    private static final String COLLIDE = "collideBoundingBox(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Lnet/minecraft/world/level/Level;Ljava/util/List;)Lnet/minecraft/world/phys/Vec3;";

    /**
     * The movement of the running {@code collideBoundingBox}, for the wrapper below. It is not taken with {@code @Local}: when another mod wraps the same
     * call, MixinExtras chains the wrappers through a bridge method that does not carry the extra argument, and the class fails verification at
     * startup ("Bad local variable type", issue 701).
     */
    @Inject(method = COLLIDE, at = @At("HEAD"), require = 0)
    private static void legacyconnector$astralMovement(Entity entity, Vec3 movement, AABB box, Level level, List<VoxelShape> shapes, CallbackInfoReturnable<Vec3> cir) {
        AstralCollision1165.enter(movement);
    }

    @WrapOperation(method = COLLIDE, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;collectColliders(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/level/Level;Ljava/util/List;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;"), require = 0, require = 0)
    private static List<VoxelShape> legacyconnector$astralVoxelCollision(Entity entity, Level level, List<VoxelShape> entityShapes, AABB area,
            Operation<List<VoxelShape>> original) {
        return AstralCollision1165.withExtraBoxes(original.call(entity, level, entityShapes, area), entity, area);
    }

    @ModifyReturnValue(method = COLLIDE, at = @At("RETURN"), require = 0)
    private static Vec3 legacyconnector$astralEntityCollision(Vec3 allowed, @Local(argsOnly = true) Entity entity, @Local(argsOnly = true) Vec3 movement) {
        return AstralCollision1165.wrap(allowed, entity, movement);
    }
}
