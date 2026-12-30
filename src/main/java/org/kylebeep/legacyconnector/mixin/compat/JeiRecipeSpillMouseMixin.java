package org.kylebeep.legacyconnector.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import org.kylebeep.legacyconnector.compat.jei.JeiSpill;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/** PACK COMPAT (JEI): the mouse on what an old mod's page has past its frame (see {@link JeiRecipeSpillMixin}). */
@Pseudo
@Mixin(targets = "mezz.jei.library.gui.recipes.RecipeLayout", remap = false)
public abstract class JeiRecipeSpillMouseMixin {
    @ModifyReturnValue(method = "isMouseOver", at = @At("RETURN"), remap = false, require = 0)
    private boolean legacyconnector$pastTheFrame(boolean over, double x, double y) {
        return over || JeiSpill.over((IRecipeLayoutDrawable<?>) (Object) this, x, y);
    }
}
