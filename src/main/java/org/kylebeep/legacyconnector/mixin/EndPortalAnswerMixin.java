package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.kylebeep.legacyconnector.core.entity.EndPortalAsks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Whether an entity in an end portal may go: what its journey changes in the world waits for this answer ({@link EndPortalAsks}). */
@Mixin({Entity.class, ServerPlayer.class})
public abstract class EndPortalAnswerMixin {
    @WrapOperation(method = "changeDimension", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/neoforged/neoforge/common/CommonHooks;onTravelToDimension(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/resources/ResourceKey;)Z"))
    private boolean legacyconnector$endPortalAnswer(Entity entity, ResourceKey<Level> to, Operation<Boolean> original) {
        boolean allowed = original.call(entity, to);
        EndPortalAsks.answered(entity, allowed);
        return allowed;
    }
}
