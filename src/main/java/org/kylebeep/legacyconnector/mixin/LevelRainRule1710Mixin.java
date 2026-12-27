package org.kylebeep.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.kylebeep.legacyconnector.v1_7_10.bridge.WorldRules1710;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A 1.7.10 mod that replaced the world's rule for rain on a place ({@code canLightningStrikeAt}) answers for the game too: no rain where its winter brings
 * snow. Priority 1100 as in {@link LevelRainingAtHookMixin}.
 */
@Mixin(value = Level.class, priority = 1100)
public abstract class LevelRainRule1710Mixin {
    @Inject(method = "isRainingAt", at = @At("RETURN"), cancellable = true, require = 0)
    private void legacyconnector$modsRain(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        Boolean own = WorldRules1710.rains((Level) (Object) this, pos);
        if (own != null) cir.setReturnValue(own);
    }
}
