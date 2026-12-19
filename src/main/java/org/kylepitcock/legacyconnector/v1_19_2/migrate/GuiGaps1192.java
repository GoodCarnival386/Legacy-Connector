package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.gui.screens.inventory.tooltip.DefaultTooltipPositioner;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.block.entity.SignBlockEntity;

/**
 * Client members of 1.19.2 that 1.21.1 reshaped or removed, from the ATM8 whole-pack audit (forward stage C). Calls that keep their receiver and only
 * trade the {@code PoseStack} for a {@code GuiGraphics} are {@code =args} rows ({@link Gui1192#graphics}); these are the ones that need a helper.
 */
public final class GuiGaps1192 {
    private GuiGaps1192() {}

    /**
     * {@code RecipeBookComponent.removed()}: 1.19.2 turned the keyboard's key-repeat-to-screen flag off when the recipe book closed; 1.21.1 has no
     * such flag (keys always repeat to screens), so there is nothing left to do.
     */
    public static void removed(RecipeBookComponent book) {}

    /**
     * Forge 43 {@code Screen.renderTooltipInternal(poseStack, components, x, y)}: drawn by {@code GuiGraphics} in 1.21.1, with the screen's font and
     * vanilla's default placement (1.19.2's).
     */
    public static void renderTooltipInternal(Screen screen, PoseStack poseStack, List<ClientTooltipComponent> components, int x, int y) {
        Gui1192.graphics(poseStack).renderTooltipInternal(Minecraft.getInstance().font, components, x, y, DefaultTooltipPositioner.INSTANCE);
    }

    /** {@code Minecraft.getProfileProperties()}: the signed-in profile's properties (1.20.2 dropped the separately fetched copy). */
    public static com.mojang.authlib.properties.PropertyMap getProfileProperties(Minecraft minecraft) {
        return minecraft.getGameProfile().getProperties();
    }

    /** {@code LocalPlayer.openTextEdit(sign)}: 1.20 signs have two sides; 1.19.2 edited the only one, the front. */
    public static void openTextEdit(LocalPlayer player, SignBlockEntity sign) {
        player.openTextEdit(sign, true);
    }
}
