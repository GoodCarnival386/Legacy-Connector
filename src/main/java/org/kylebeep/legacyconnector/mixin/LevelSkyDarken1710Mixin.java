package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.level.Level;
import org.kylebeep.legacyconnector.v1_12_2.bridge.CoremodSitesResults1122;
import org.kylebeep.legacyconnector.v1_12_2.dimension.DimensionTime1122;
import org.kylebeep.legacyconnector.v1_7_10.dimension.DimensionTime1710;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Forge asked a dimension's provider how bright its sun is; a 1.7.10 or 1.12.2 provider with an answer of its own decides how dark the sky light counts. */
@Mixin(Level.class)
public abstract class LevelSkyDarken1710Mixin {
    @Shadow
    private int skyDarken;

    @Inject(method = "updateSkyBrightness", at = @At("TAIL"))
    private void legacyconnector$providerSun(CallbackInfo callback) {
        Level self = (Level) (Object) this;
        skyDarken = DimensionTime1122.skyDarken(self, DimensionTime1710.skyDarken(self, skyDarken));
        // coremod hook site (no-op unless listed)
        if (CoremodSitesResults1122.SUN_FACTOR.listed()) skyDarken = CoremodSitesResults1122.skyDarken(self, skyDarken);
    }
}
