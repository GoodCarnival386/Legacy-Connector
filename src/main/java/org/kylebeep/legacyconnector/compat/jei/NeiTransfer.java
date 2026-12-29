package org.kylebeep.legacyconnector.compat.jei;

import java.util.List;
import java.util.Optional;
import legacyconnector.v1_7_10.codechicken.nei.recipe.GuiOverlayButton;
import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.transfer.IRecipeTransferError;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandler;
import mezz.jei.api.recipe.transfer.IRecipeTransferHandlerHelper;
import mezz.jei.api.registration.IRecipeTransferRegistration;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.kylebeep.legacyconnector.compat.nei.NeiBridge;
import org.kylebeep.legacyconnector.compat.nei.OverlayFill;
import org.kylebeep.legacyconnector.compat.nei.OverlayFill.Page;
import org.kylebeep.legacyconnector.compat.nei.PageButtons;
import org.kylebeep.legacyconnector.v1_7_10.gui.LegacyMenu;

/**
 * JEI's transfer button in legacy GUIs: runs the overlay handler a mod registered with NEI ({@code API.registerGuiOverlayHandler}) for the open
 * GUI and the recipe's overlay id, or shows the recipe as ghost items where the mod only said where its slots are ({@code API.registerGuiOverlay}). The
 * button is hidden where neither is registered, as NEI's was.
 */
final class NeiTransfer {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector/NEI");

    private NeiTransfer() {}

    /** {@code shown}: the recipe a page shows at the moment (a page may stand for several). */
    static void register(IRecipeTransferRegistration registration, List<RecipeType<NeiBridge.Recipe>> types,
                         java.util.function.BiFunction<NeiBridge.Recipe, IRecipeSlotsView, NeiBridge.Recipe> shown) {
        IRecipeTransferHandlerHelper helper = registration.getTransferHelper();
        for (RecipeType<NeiBridge.Recipe> type : types) add(registration, helper, type, (gui, page, slots) -> {
            return Page.of(shown.apply(page, slots));
        });
        add(registration, helper, mezz.jei.api.constants.RecipeTypes.CRAFTING, NeiTransfer::crafting);
    }

    private interface Pages<R> {
        Page of(GuiContainer gui, R recipe, IRecipeSlotsView slots);
    }

    private static <R> void add(IRecipeTransferRegistration registration, IRecipeTransferHandlerHelper helper, RecipeType<R> type, Pages<R> pages) {
        try {
            registration.addRecipeTransferHandler(new Handler<>(helper, type, pages), type);
        } catch (RuntimeException e) {
            LOG.debug("JEI refused the NEI overlay handlers of {}: {}", type.getUid(), e.toString());
        }
    }

    private record Handler<R>(IRecipeTransferHandlerHelper helper, RecipeType<R> type, Pages<R> pages) implements IRecipeTransferHandler<LegacyMenu, R> {
        @Override
        public Class<? extends LegacyMenu> getContainerClass() {
            return LegacyMenu.class;
        }

        @Override
        public Optional<MenuType<LegacyMenu>> getMenuType() {
            return Optional.empty();
        }

        @Override
        public RecipeType<R> getRecipeType() {
            return type;
        }

        @Override
        public IRecipeTransferError transferRecipe(LegacyMenu menu, R recipe, IRecipeSlotsView slots, Player player, boolean maxTransfer, boolean doTransfer) {
            if (!(menu.clientGui() instanceof GuiContainer gui)) return helper.createInternalError();
            try {
                OverlayFill.Fill fill = OverlayFill.of(gui, pages.of(gui, recipe, slots));
                if (fill == null) return helper.createInternalError();
                if (fill.moves() && !menu.getCarried().isEmpty()) return helper.createUserErrorWithTooltip(Component.literal("Put down the held items first"));
                if (doTransfer) fill.run(maxTransfer);
                GuiOverlayButton marks = doTransfer ? null : fill.marks();
                return marks == null ? null : new Marks(marks, fill.page(), org.kylebeep.legacyconnector.compat.nei.PageFit.shown(recipe));
            } catch (RuntimeException | LinkageError e) {
                LOG.debug("NEI overlay handler for {} failed: {}", gui.getClass().getName(), e.toString());
                return helper.createInternalError();
            }
        }
    }

    /** The transfer works, but not all of it is at hand, or a mod's button has more to say. */
    private record Marks(GuiOverlayButton button, Page page, org.kylebeep.legacyconnector.compat.nei.PageFit fit) implements IRecipeTransferError {
        @Override
        public Type getType() {
            return Type.COSMETIC;
        }

        @Override
        public int getButtonHighlightColor() {
            return button.canFillCraftingGrid() ? 0 : IRecipeTransferError.super.getButtonHighlightColor();
        }

        @Override
        public void showError(GuiGraphics graphics, int mouseX, int mouseY, IRecipeSlotsView slots, int recipeX, int recipeY) {
            PageButtons.drawMarks(button, graphics, recipeX, recipeY, fit, page.frameX(), page.frameY());
        }

        @Override
        public void getTooltip(ITooltipBuilder tooltip) {
            for (String line : PageButtons.tooltip(button, button.xPosition, button.yPosition)) tooltip.add(Component.literal(line));
        }
    }

    private static Page crafting(GuiContainer gui, RecipeHolder<CraftingRecipe> holder, IRecipeSlotsView slots) {
        return OverlayFill.crafting(gui, holder.value(), () -> {
            List<List<net.minecraft.world.item.ItemStack>> shown = new java.util.ArrayList<>();
            for (var slot : slots.getSlotViews(RecipeIngredientRole.INPUT)) shown.add(slot.getItemStacks().toList());
            return shown;
        });
    }
}
