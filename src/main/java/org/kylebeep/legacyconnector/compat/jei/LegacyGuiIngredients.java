package org.kylebeep.legacyconnector.compat.jei;

import java.util.List;
import java.util.Optional;
import mezz.jei.api.gui.builder.IClickableIngredientFactory;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.runtime.IClickableIngredient;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;
import org.kylebeep.legacyconnector.compat.nei.GuiIngredients;

/** What a legacy screen shows under the mouse besides its slots ({@link GuiIngredients}), as an ingredient JEI can look up (R and U, click). */
final class LegacyGuiIngredients {
    private LegacyGuiIngredients() {}

    static Optional<IClickableIngredient<?>> first(IClickableIngredientFactory factory, List<GuiIngredients.Found> found) {
        for (var f : found) {
            Rect2i area = new Rect2i(f.x(), f.y(), f.width(), f.height());
            try {
                Optional<? extends IClickableIngredient<?>> built = f.ingredient() instanceof FluidStack fluid
                        ? factory.createBuilder(NeoForgeTypes.FLUID_STACK, fluid).buildWithArea(area) : factory.createBuilder((ItemStack) f.ingredient()).buildWithArea(area);
                if (built.isPresent()) return Optional.of(built.get());
            } catch (RuntimeException | LinkageError e) {
                // JEI does not take it: the next one
            }
        }
        return Optional.empty();
    }
}
