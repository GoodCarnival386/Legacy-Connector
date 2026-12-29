package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.PortalProcessor;
import net.minecraft.world.level.portal.DimensionTransition;
import org.kylebeep.legacyconnector.core.entity.EndPortalAsks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** An entity an old mod held back in an end portal is asked again in the next tick ({@link EndPortalAsks}). */
@Mixin(Entity.class)
public abstract class EntityEndPortalAsksMixin {
    @Shadow
    public PortalProcessor portalProcess;

    @WrapOperation(method = "handlePortal", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/Entity;changeDimension(Lnet/minecraft/world/level/portal/DimensionTransition;)Lnet/minecraft/world/entity/Entity;"))
    private Entity legacyconnector$oldModsAreAskedAgain(Entity entity, DimensionTransition transition, Operation<Entity> original) {
        return EndPortalAsks.journey(portalProcess == null ? null : portalProcess.portal, entity, () -> original.call(entity, transition));
    }
}
