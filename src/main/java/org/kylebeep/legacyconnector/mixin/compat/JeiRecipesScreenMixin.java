package org.kylebeep.legacyconnector.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.kylebeep.legacyconnector.compat.jei.JeiSpill;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * PACK COMPAT (JEI): the window takes the mouse on its own area only, so what an old mod's page has beside it (a result slot, the page's buttons) would
 * be shown but never clicked (see {@link JeiRecipeSpillMixin}).
 */
@Pseudo
@Mixin(targets = "mezz.jei.gui.recipes.RecipesGui", remap = false)
public abstract class JeiRecipesScreenMixin {
    @Shadow(remap = false)
    public abstract boolean isOpen();

    @ModifyReturnValue(method = "isMouseOver", at = @At("RETURN"), remap = false, require = 0)
    private boolean legacyconnector$besideTheWindow(boolean over, double x, double y) {
        return over || isOpen() && JeiSpill.over(x, y);
    }
}
