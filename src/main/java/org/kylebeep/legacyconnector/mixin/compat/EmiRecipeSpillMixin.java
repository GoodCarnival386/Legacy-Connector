package org.kylebeep.legacyconnector.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import org.kylebeep.legacyconnector.compat.emi.EmiSpill;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * PACK COMPAT (EMI): a click on what an old mod's page has past its frame ({@link org.kylebeep.legacyconnector.compat.nei.PageSpill}). EMI shows
 * it and its tooltips, but looks for a clicked slot only inside the frame. This is that first test; the one of each slot follows as it is.
 */
@Pseudo
@Mixin(targets = "dev.emi.emi.screen.RecipeScreen", remap = false)
public abstract class EmiRecipeSpillMixin {
    @ModifyExpressionValue(method = "mouseClicked", at = @At(value = "INVOKE", target = "Ldev/emi/emi/api/widget/Bounds;contains(II)Z", ordinal = 0),
            remap = false, require = 0)
    private boolean legacyconnector$pastTheFrame(boolean inside, @Local(argsOnly = true, ordinal = 0) double x, @Local(argsOnly = true, ordinal = 1) double y) {
        return inside || EmiSpill.over(this, x, y);
    }
}
