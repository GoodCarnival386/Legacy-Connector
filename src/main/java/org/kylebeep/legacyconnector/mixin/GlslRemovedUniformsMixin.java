package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.blaze3d.preprocessor.GlslPreprocessor;
import java.util.List;
import org.kylebeep.legacyconnector.core.glsl.RemovedUniforms;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Every source on its way to the driver, one a mod compiles itself to try its change included, gets the 1.20.1 uniforms it still names. */
@Mixin(GlslPreprocessor.class)
public abstract class GlslRemovedUniformsMixin {
    @ModifyReturnValue(method = "process", at = @At("RETURN"), require = 0)
    private List<String> legacyconnector$removedUniforms(List<String> parts) {
        return RemovedUniforms.declare(parts);
    }
}
