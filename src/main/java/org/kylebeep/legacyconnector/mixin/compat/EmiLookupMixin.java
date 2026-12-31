package org.kylebeep.legacyconnector.mixin.compat;

import org.kylebeep.legacyconnector.compat.emi.EmiSteps;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.llamalad7.mixinextras.sugar.Local;

/**
 * PACK COMPAT (EMI): what a recipe screen is opened for. EMI does not pass it on to the pages, and a page that stands for many recipes
 * ({@link org.kylebeep.legacyconnector.compat.nei.RecipeGroups}) shows the one that was asked for.
 */
@Pseudo
@Mixin(targets = "dev.emi.emi.api.EmiApi", remap = false)
public abstract class EmiLookupMixin {
    @Inject(method = "setPages", at = @At("HEAD"), remap = false, require = 0)
    private static void legacyconnector$lookup(CallbackInfo ci, @Local(argsOnly = true, ordinal = 0) dev.emi.emi.api.stack.EmiIngredient stack) {
        EmiSteps.opening(stack);
    }

    @Inject(method = "displayRecipes", at = @At("HEAD"), remap = false, require = 0)
    private static void legacyconnector$recipes(CallbackInfo ci) {
        EmiSteps.lookingUp(false);
    }

    @Inject(method = "displayUses", at = @At("HEAD"), remap = false, require = 0)
    private static void legacyconnector$uses(CallbackInfo ci) {
        EmiSteps.lookingUp(true);
    }
}
