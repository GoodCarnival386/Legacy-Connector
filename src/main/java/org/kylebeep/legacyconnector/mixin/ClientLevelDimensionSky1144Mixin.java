package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.kylebeep.legacyconnector.v1_14_4.client.DimensionSky1144;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The sky of a 1.14.4 mod's dimension ({@link DimensionSky1144}); applied only with mods of that version. */
@Mixin(ClientLevel.class)
public abstract class ClientLevelDimensionSky1144Mixin {
    @Inject(method = "getSkyDarken(F)F", at = @At("RETURN"), cancellable = true)
    private void legacyconnector$sunBrightness(float partialTick, CallbackInfoReturnable<Float> cir) {
        Float now = cir.getReturnValue();
        Float asked = DimensionSky1144.ask((ClientLevel) (Object) this, "getSunBrightness", now, d -> d.getSunBrightness(partialTick));
        if (asked != now) cir.setReturnValue(asked);
    }

    @Inject(method = "getSkyColor", at = @At("RETURN"), cancellable = true)
    private void legacyconnector$skyColor(Vec3 pos, float partialTick, CallbackInfoReturnable<Vec3> cir) {
        Vec3 now = cir.getReturnValue();
        Vec3 asked = DimensionSky1144.ask((ClientLevel) (Object) this, "getSkyColor", now, d -> d.getSkyColor(BlockPos.containing(pos), partialTick));
        if (asked != now) cir.setReturnValue(asked);
    }

    @Inject(method = "getCloudColor", at = @At("RETURN"), cancellable = true)
    private void legacyconnector$cloudColor(float partialTick, CallbackInfoReturnable<Vec3> cir) {
        Vec3 now = cir.getReturnValue();
        Vec3 asked = DimensionSky1144.ask((ClientLevel) (Object) this, "getCloudColor", now, d -> d.getCloudColor(partialTick));
        if (asked != now) cir.setReturnValue(asked);
    }

    @Inject(method = "getStarBrightness", at = @At("RETURN"), cancellable = true)
    private void legacyconnector$starBrightness(float partialTick, CallbackInfoReturnable<Float> cir) {
        Float now = cir.getReturnValue();
        Float asked = DimensionSky1144.ask((ClientLevel) (Object) this, "getStarBrightness", now, d -> d.getStarBrightness(partialTick));
        if (asked != now) cir.setReturnValue(asked);
    }
}
