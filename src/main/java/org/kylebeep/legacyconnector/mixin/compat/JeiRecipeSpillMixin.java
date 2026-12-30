package org.kylebeep.legacyconnector.mixin.compat;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import net.minecraft.client.gui.GuiGraphics;
import org.kylebeep.legacyconnector.compat.jei.JeiSpill;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * PACK COMPAT (JEI): the pages of old mods that go over the edge of the recipe window ({@link org.kylebeep.legacyconnector.compat.nei.PageSpill}).
 * NEI and the old JEI drew them whole; JEI 19 cuts every recipe to its list and takes no mouse beside it. Other recipes are cut as before.
 */
@Pseudo
@Mixin(targets = "mezz.jei.gui.recipes.RecipeGuiLayouts", remap = false)
public abstract class JeiRecipeSpillMixin {
    @Shadow(remap = false)
    public abstract List<IRecipeLayoutDrawable<?>> getVisibleRecipeLayouts();

    @Shadow(remap = false)
    @Final
    private List<?> recipeLayoutsWithButtons;

    @Inject(method = "draw", at = @At("HEAD"), remap = false, require = 0)
    private void legacyconnector$atTheEdge(CallbackInfoReturnable<?> cir) {
        JeiSpill.place(recipeLayoutsWithButtons);
        // only a list JEI scrolls is cut to its frame, which asks again below
        JeiSpill.clip(getVisibleRecipeLayouts(), 0, Integer.MIN_VALUE, 0, Integer.MAX_VALUE);
    }

    @WrapOperation(method = "draw", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;enableScissor(IIII)V"), remap = false, require = 0)
    private void legacyconnector$wholePages(GuiGraphics graphics, int left, int top, int right, int bottom, Operation<Void> original) {
        int[] area = JeiSpill.clip(getVisibleRecipeLayouts(), left, top, right, bottom);
        original.call(graphics, area[0], area[1], area[2], area[3]);
    }

    /** Around the method, not at its return: JEI 19.70 keeps the viewport where the method had {@code this}. */
    @WrapMethod(method = "isInsideViewport", remap = false, require = 0)
    private boolean legacyconnector$besideTheList(double x, double y, Operation<Boolean> original) {
        return original.call(x, y) || JeiSpill.over(x, y);
    }
}
