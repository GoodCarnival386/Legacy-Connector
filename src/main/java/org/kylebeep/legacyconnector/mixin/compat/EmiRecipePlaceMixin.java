package org.kylebeep.legacyconnector.mixin.compat;

import com.llamalad7.mixinextras.sugar.Local;
import dev.emi.emi.api.recipe.EmiRecipe;
import org.kylebeep.legacyconnector.compat.emi.EmiSpill;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * PACK COMPAT (EMI): an old mod's page drawn to break out of NEI's window (Avaritia) stands at the side of EMI's, which is wider and would have the
 * torn edge inside. The buttons beside a recipe follow its place.
 */
@Pseudo
@Mixin(targets = "dev.emi.emi.screen.RecipeDisplay", remap = false)
public abstract class EmiRecipePlaceMixin {
    @Shadow(remap = false)
    @Final
    public EmiRecipe recipe;

    @ModifyVariable(method = "getWidgets", at = @At(value = "STORE", ordinal = 1), index = 5, remap = false, require = 0)
    private int legacyconnector$atTheEdge(int at, @Local(argsOnly = true, ordinal = 0) int x, @Local(argsOnly = true, ordinal = 2) int width) {
        return EmiSpill.place(recipe, at, x, width);
    }
}
