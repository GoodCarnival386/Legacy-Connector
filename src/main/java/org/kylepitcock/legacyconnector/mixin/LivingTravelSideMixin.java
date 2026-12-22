package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import org.kylepitcock.legacyconnector.util.TravelSide;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The server moves an older mod's entity whose class answers {@code isControlledByLocalInstance} itself, as up to 1.19.2 (see {@link TravelSide}). */
@Mixin({LivingEntity.class, FlyingMob.class})
public abstract class LivingTravelSideMixin {
    @ModifyExpressionValue(method = "travel", at = @At(value = "INVOKE", target = "isControlledByLocalInstance()Z"), require = 0)
    private boolean legacyconnector$serverMovesToo(boolean steeredHere) {
        return TravelSide.moves((LivingEntity) (Object) this, steeredHere);
    }
}
