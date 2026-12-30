package org.kylebeep.legacyconnector.compat.nei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.codechicken.nei.recipe.GuiOverlayButton;
import legacyconnector.v1_7_10.codechicken.nei.recipe.GuiRecipeButton;
import legacyconnector.v1_7_10.codechicken.nei.recipe.RecipeHandlerRef;
import legacyconnector.v1_7_10.cpw.mods.fml.common.eventhandler.SubscribeEvent;
import legacyconnector.v1_7_10.net.minecraftforge.common.MinecraftForge;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The buttons mods add beside a recipe, replace or take away, as GTNH's NEI asked for them. */
class PageButtonsTest {
    private Object listener;

    @BeforeAll
    static void bootstrap() throws Exception {
        NeiRecipeIdsTest.bootstrap();
    }

    @AfterEach
    void unregister() {
        if (listener != null) MinecraftForge.EVENT_BUS.unregister(listener);
    }

    private static OverlayFill.Page page() {
        return OverlayFill.Page.of(NeiBridge.recipes(new NeiResultSideTest.BetweenInputs()).get(0));
    }

    private void listen(Object listener) {
        MinecraftForge.EVENT_BUS.register(this.listener = listener);
    }

    /** IC2's ore washing page casts the game's open screen to NEI's recipe window. */
    @Test
    void thePagesOwnCodeSeesNeisWindowAsTheOpenScreen() {
        RecipeScreen screen = new RecipeScreen(new NeiResultSideTest.BetweenInputs(), 0, 0, 0);
        assertSame(screen, screen.during(() -> legacyconnector.v1_7_10.net.minecraft.client.Minecraft.mcc$get$currentScreen(null)));
        assertEquals(null, RecipeScreen.open());
    }

    @Test
    void withoutAModThereIsOnlyTheTransferButton() {
        assertEquals(List.of(GuiOverlayButton.class), PageButtons.all(null, page(), 160, 60).stream().map(Object::getClass).toList());
        assertTrue(PageButtons.added(null, page(), 160, 60).isEmpty());
    }

    @Test
    void anAddedButtonIsShownAndTakesTheClick() {
        Adds adds = new Adds();
        listen(adds);
        List<GuiRecipeButton> added = PageButtons.added(null, page(), 160, 60);
        assertEquals(1, added.size());
        assertEquals(160, adds.width);
        assertTrue(PageButtons.press(added.get(0)));
        assertEquals(1, ((Example) added.get(0)).clicks);
        assertEquals(List.of("Example", "\u00a77CTRL - More"), PageButtons.tooltip(added.get(0), 0, 0));
        added.get(0).enabled = false;
        assertFalse(PageButtons.press(added.get(0)));
    }

    @Test
    void aCancelledFirstEventLeavesNoOtherButton() {
        listen(new Cancels());
        assertTrue(PageButtons.all(null, page(), 160, 60).isEmpty());
    }

    @Test
    void aReplacedTransferButtonIsTheOneTheViewerUses() {
        listen(new Replaces());
        OverlayFill.Page page = page();
        GuiOverlayButton button = PageButtons.transfer(null, page);
        assertTrue(PageButtons.replaced(button));
        assertFalse(button.requireShiftForOverlayRecipe());
        assertSame(button, PageButtons.transfer(null, page));
        assertTrue(PageButtons.added(null, page, 160, 60).isEmpty());
        assertFalse(PageButtons.replaced(new GuiOverlayButton(null, button.handlerRef, 0, 0)));
    }

    public static class Example extends GuiRecipeButton {
        int clicks;

        Example(RecipeHandlerRef ref) {
            super(ref, 0, 0, 90, "x");
        }

        @Override public List<String> handleTooltip(List<String> tip) { tip.add("Example"); return tip; }
        @Override public Map<String, String> handleHotkeys(int x, int y, Map<String, String> keys) { keys.put("CTRL", "More"); return keys; }
        @Override public void lastKeyTyped(char c, int key) {}
        @Override public void drawItemOverlay() {}
        @Override public void mouseReleased(int x, int y) { clicks++; }
    }

    public static class Adds {
        int width;

        @SubscribeEvent
        public void buttons(GuiRecipeButton.UpdateRecipeButtonsEvent.Post event) {
            width = event.width;
            event.buttonList.add(new Example(event.handlerRef));
        }
    }

    public static class Cancels {
        @SubscribeEvent
        public void buttons(GuiRecipeButton.UpdateRecipeButtonsEvent.Pre event) {
            event.setCanceled(true);
        }
    }

    public static class Replaces {
        @SubscribeEvent
        public void buttons(GuiRecipeButton.UpdateRecipeButtonsEvent.Post event) {
            event.buttonList = new ArrayList<>(event.buttonList);
            event.buttonList.replaceAll(old -> old instanceof GuiOverlayButton own ? new Own(own) : old);
        }
    }

    public static class Own extends GuiOverlayButton {
        Own(GuiOverlayButton old) {
            super(old.firstGui, old.handlerRef, old.xPosition, old.yPosition);
        }
    }
}
