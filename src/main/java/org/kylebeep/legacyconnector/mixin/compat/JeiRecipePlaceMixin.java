package org.kylebeep.legacyconnector.mixin.compat;

import mezz.jei.api.gui.IRecipeLayoutDrawable;
import org.kylebeep.legacyconnector.compat.jei.JeiSpill;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;

/** PACK COMPAT (JEI): lets {@link JeiSpill} move a recipe with its buttons. */
@Pseudo
@Mixin(targets = "mezz.jei.gui.recipes.RecipeLayoutWithButtons", remap = false)
public abstract class JeiRecipePlaceMixin implements JeiSpill.Placed {
    @Shadow(remap = false)
    @Final
    private IRecipeLayoutDrawable<?> recipeLayout;

    @Shadow(remap = false)
    public abstract void updateBounds(int x, int y);

    @Override
    public IRecipeLayoutDrawable<?> legacyconnector$layout() {
        return recipeLayout;
    }

    @Override
    public void legacyconnector$place(int x, int y) {
        updateBounds(x, y);
    }
}
