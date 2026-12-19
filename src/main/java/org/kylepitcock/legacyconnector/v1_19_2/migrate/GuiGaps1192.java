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

    // ---- group 4 ---------------------------------------------------------------------------------------------------------------------------

    /** Forge 43 {@code InventoryScreen.renderEntityInInventoryRaw(x, y, scale, angleX, angleY, entity)}: the angles already worked out from the mouse. */
    public static void renderEntityInInventoryRaw(int x, int y, int scale, float angleX, float angleY, net.minecraft.world.entity.LivingEntity entity) {
        org.kylepitcock.legacyconnector.v1_20_1.migrate.MiddleClientCompat.renderEntityInInventoryFollowsAngle(Gui1192.graphics(), x, y, scale, angleX, angleY,
                entity);
    }

    /**
     * 1.19.2 {@code LevelRenderer.addChainedFilledBoxVertices(builder, ...)}: the vertices in the coordinates given (1.21.1 transforms them by a pose
     * first; an identity pose keeps them as they were).
     */
    public static void addChainedFilledBoxVertices(org.kylepitcock.legacyconnector.v1_20_1.migrate.CompatBufferBuilder builder, double minX, double minY, double minZ, double maxX,
            double maxY, double maxZ, float red, float green, float blue, float alpha) {
        net.minecraft.client.renderer.LevelRenderer.addChainedFilledBoxVertices(new PoseStack(), builder, minX, minY, minZ, maxX, maxY, maxZ, red, green,
                blue, alpha);
    }

    /** 1.19.2 {@code setInitialFocus(listener)} and {@code magicalSpecialHackyFocus(listener)} on a container: both set the focus. */
    public static void setFocused(net.minecraft.client.gui.components.AbstractSelectionList<?> container,
            net.minecraft.client.gui.components.events.GuiEventListener listener) {
        container.setFocused(listener);
    }

    /** {@code LocalPlayer.chatSigned(message, preview)}: sends the chat message (1.21.1 signs it on the way out; previews are gone). */
    public static void chatSigned(LocalPlayer player, String message, net.minecraft.network.chat.Component preview) {
        player.connection.sendChat(message);
    }

    /** {@code SimpleSoundInstance.forRecord(sound, x, y, z)}: a jukebox song at that place. */
    public static net.minecraft.client.resources.sounds.SimpleSoundInstance forRecord(net.minecraft.sounds.SoundEvent sound, double x, double y, double z) {
        return net.minecraft.client.resources.sounds.SimpleSoundInstance.forJukeboxSong(sound, new net.minecraft.world.phys.Vec3(x, y, z));
    }

    /** The placement 1.19.2 tooltips had (a parameter 1.20 added to the pre-render event); takes the event's stack only to fit an {@code =args} token. */
    public static net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner defaultPositioner(net.minecraft.world.item.ItemStack stack) {
        return DefaultTooltipPositioner.INSTANCE;
    }
}
