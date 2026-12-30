package org.kylebeep.legacyconnector.compat.jei;

import java.lang.ref.WeakReference;
import java.util.List;
import java.util.function.BiFunction;
import legacyconnector.v1_7_10.codechicken.nei.recipe.GuiRecipeButton;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.buttons.IButtonState;
import mezz.jei.api.gui.buttons.IIconButtonController;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.inputs.IJeiUserInput;
import mezz.jei.api.recipe.advanced.IRecipeButtonControllerFactory;
import mezz.jei.api.registration.IAdvancedRegistration;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import org.kylebeep.legacyconnector.compat.nei.NeiBridge;
import org.kylebeep.legacyconnector.compat.nei.OverlayFill;
import org.kylebeep.legacyconnector.compat.nei.PageButtons;

/** The buttons mods add beside a recipe of an NEI handler ({@link PageButtons}), in JEI's column of recipe buttons. JEI asks each factory for one. */
final class JeiPageButtons implements IRecipeButtonControllerFactory {
    /** As many as a page of the usual height has room for besides JEI's own two. */
    private static final int PLACES = 3;

    private static WeakReference<IRecipeLayoutDrawable<?>> lastLayout = new WeakReference<>(null);
    private static List<GuiRecipeButton> lastButtons = List.of();

    private final int place;
    private final BiFunction<NeiBridge.Recipe, IRecipeSlotsView, NeiBridge.Recipe> shown;

    private JeiPageButtons(int place, BiFunction<NeiBridge.Recipe, IRecipeSlotsView, NeiBridge.Recipe> shown) {
        this.place = place;
        this.shown = shown;
    }

    static void register(IAdvancedRegistration registration, BiFunction<NeiBridge.Recipe, IRecipeSlotsView, NeiBridge.Recipe> shown) {
        for (int i = 0; i < PLACES; i++) registration.addRecipeButtonFactory(new JeiPageButtons(i, shown));
    }

    @Override
    public <T> IIconButtonController createButtonController(IRecipeLayoutDrawable<T> layout) {
        if (!(layout.getRecipe() instanceof NeiBridge.Recipe page) || page.handler() == null) return null;
        NeiBridge.Recipe recipe = shown.apply(page, layout.getRecipeSlotsView());
        if (lastLayout.get() != layout) {
            Rect2i rect = layout.getRect();
            lastButtons = PageButtons.added(PageButtons.openGui(), OverlayFill.Page.of(recipe), rect.getWidth(), rect.getHeight());
            lastLayout = new WeakReference<>(layout);
        }
        return place < lastButtons.size() ? new Controller(lastButtons.get(place), layout, OverlayFill.Page.of(recipe)) : null;
    }

    private record Controller(GuiRecipeButton button, IRecipeLayoutDrawable<?> layout, OverlayFill.Page page) implements IIconButtonController {
        /** The button draws itself. */
        private static final IDrawable NOTHING = new IDrawable() {
            @Override
            public int getWidth() {
                return GuiRecipeButton.BUTTON_WIDTH;
            }

            @Override
            public int getHeight() {
                return GuiRecipeButton.BUTTON_HEIGHT;
            }

            @Override
            public void draw(GuiGraphics graphics, int x, int y) {
            }
        };

        @Override
        public void initState(IButtonState state) {
            state.setIcon(NOTHING);
            updateState(state);
        }

        @Override
        public void updateState(IButtonState state) {
            state.setVisible(button.visible);
            state.setActive(button.enabled);
        }

        @Override
        public boolean onPress(IJeiUserInput input) {
            return input.isSimulate() ? button.visible && button.enabled : PageButtons.press(button);
        }

        @Override
        public void getTooltips(ITooltipBuilder tooltip) {
            for (String line : PageButtons.tooltip(button, button.xPosition, button.yPosition)) tooltip.add(Component.literal(line));
        }

        @Override
        public void drawExtras(GuiGraphics graphics, Rect2i area, int mouseX, int mouseY, float partialTicks) {
            PageButtons.draw(button, graphics, area.getX() + (area.getWidth() - button.width) / 2, area.getY() + (area.getHeight() - button.height) / 2,
                    mouseX, mouseY);
            if (area.contains(mouseX, mouseY)) PageButtons.drawMarks(button, graphics, layout.getRect().getX(), layout.getRect().getY(),
                    org.kylebeep.legacyconnector.compat.nei.PageFit.shown(layout.getRecipe()), page.frameX(), page.frameY());
        }
    }
}
