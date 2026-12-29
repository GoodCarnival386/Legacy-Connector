package org.kylebeep.legacyconnector.compat.emi;

import dev.emi.emi.api.EmiApi;
import dev.emi.emi.api.recipe.EmiPlayerInventory;
import dev.emi.emi.api.recipe.EmiRecipe;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.recipe.handler.EmiCraftContext;
import dev.emi.emi.api.recipe.handler.EmiRecipeHandler;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.Widget;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingRecipe;
import org.kylebeep.legacyconnector.compat.nei.OverlayFill;
import org.kylebeep.legacyconnector.compat.nei.PageButtons;
import org.kylebeep.legacyconnector.v1_7_10.gui.LegacyMenu;
import org.slf4j.LoggerFactory;

/** EMI's fill button in legacy GUIs: {@link OverlayFill}. There is none where a mod registered nothing for the GUI, as in NEI. */
final class EmiFill implements EmiRecipeHandler<LegacyMenu> {
    @Override
    public EmiPlayerInventory getInventory(AbstractContainerScreen<LegacyMenu> screen) {
        return new EmiPlayerInventory(Minecraft.getInstance().player);
    }

    @Override
    public boolean supportsRecipe(EmiRecipe recipe) {
        var screen = EmiApi.getHandledScreen();
        return screen != null && screen.getMenu() instanceof LegacyMenu menu && fill(recipe, menu) != null;
    }

    @Override
    public boolean canCraft(EmiRecipe recipe, EmiCraftContext<LegacyMenu> context) {
        var fill = fill(recipe, context.getScreenHandler());
        return fill != null && (!fill.moves() || context.getScreenHandler().getCarried().isEmpty());
    }

    @Override
    public boolean craft(EmiRecipe recipe, EmiCraftContext<LegacyMenu> context) {
        var fill = fill(recipe, context.getScreenHandler());
        if (fill == null) return false;
        try {
            fill.run(context.getAmount() > 1);
            return true;
        } catch (RuntimeException | LinkageError e) {
            LoggerFactory.getLogger("LegacyConnector/NEI").warn("NEI overlay handler for {} failed: {}", fill.gui().getClass().getName(), e.toString());
            return false;
        }
    }

    @Override
    public List<ClientTooltipComponent> getTooltip(EmiRecipe recipe, EmiCraftContext<LegacyMenu> context) {
        if (context.getScreenHandler().getCarried().isEmpty()) {
            var fill = fill(recipe, context.getScreenHandler());
            var button = fill == null ? null : fill.marks();
            return button == null ? List.of() : PageButtons.tooltip(button, button.xPosition, button.yPosition).stream()
                    .map(line -> ClientTooltipComponent.create(Component.literal(line).getVisualOrderText())).toList();
        }
        return List.of(ClientTooltipComponent.create(Component.literal("Put down the held items first").getVisualOrderText()));
    }

    /** EMI asks for this while the mouse is on its fill button. */
    @Override
    public void render(EmiRecipe recipe, EmiCraftContext<LegacyMenu> context, List<Widget> widgets, GuiGraphics graphics) {
        var fill = fill(recipe, context.getScreenHandler());
        var button = fill == null ? null : fill.marks();
        var fit = recipe instanceof LegacyConnectorEmiPlugin.Recipe own ? own.fit() : org.kylebeep.legacyconnector.compat.nei.PageFit.FULL;
        if (button != null) PageButtons.drawMarks(button, graphics, 0, 0, fit, fill.page().frameX(), fill.page().frameY());
    }

    private static OverlayFill.Fill fill(EmiRecipe recipe, LegacyMenu menu) {
        if (!(menu.clientGui() instanceof GuiContainer gui)) return null;
        try {
            return OverlayFill.of(gui, page(recipe, gui));
        } catch (RuntimeException | LinkageError e) {
            return null; // a handler that fails has no button
        }
    }

    private static OverlayFill.Page page(EmiRecipe recipe, GuiContainer gui) {
        if (recipe instanceof LegacyConnectorEmiPlugin.Recipe own) {
            return OverlayFill.Page.of(own.shown());
        }
        if (recipe.getCategory() != VanillaEmiRecipeCategories.CRAFTING) return null;
        var holder = recipe.getBackingRecipe();
        if (holder == null || !(holder.value() instanceof CraftingRecipe crafting)) return null;
        return OverlayFill.crafting(gui, crafting, () -> {
            List<List<ItemStack>> slots = new ArrayList<>();
            for (var in : recipe.getInputs()) slots.add(in.getEmiStacks().stream().map(EmiStack::getItemStack).toList());
            return slots;
        });
    }
}
