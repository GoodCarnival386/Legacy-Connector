package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.network.DisconnectionDetails;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.MenuType;
import org.joml.Matrix4f;

/** Client-side counterpart of {@link MissingMembers1201} (kept apart so a server never loads client classes). */
public final class MissingMembersClient1201 {
    private MissingMembersClient1201() {
    }

    /** 1.20.1 {@code MenuScreens.getScreenFactory(type, minecraft, id, title)}: the screen constructor registered for the menu type. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static Optional screenFactory(MenuType type, Minecraft minecraft, int id, Component title) {
        return MenuScreens.getScreenFactory(type);
    }

    /**
     * 1.20.1 {@code LevelRenderer.renderClouds(pose, projection, partialTick, x, y, z)}: the pose stack already carried the view; 1.21.1 multiplies a separate
     * view matrix in first, which is the identity here.
     */
    public static void renderClouds(LevelRenderer renderer, PoseStack pose, Matrix4f projection, float partialTick, double x, double y, double z) {
        renderer.renderClouds(pose, new Matrix4f(), projection, partialTick, x, y, z);
    }

    /** 1.20.1 {@code ClientPacketListener.onDisconnect(reason)}. */
    public static void onDisconnect(ClientPacketListener listener, Component reason) {
        listener.onDisconnect(new DisconnectionDetails(reason));
    }

    /**
     * 1.20.1 {@code GameRenderer.renderLevel(partialTick, finishNanos, pose)}: draws the level for the current camera. 1.21.1 takes the frame's delta tracker
     * and builds its own pose stack (the caller's was a fresh one too).
     */
    public static void renderLevel(GameRenderer renderer, float partialTick, long finishNanos, PoseStack pose) {
        renderer.renderLevel(Minecraft.getInstance().getTimer());
    }

    /** 1.20.1 {@code RenderType.asOptional()}: the render type itself, wrapped (its cached self-optional). */
    public static Optional<net.minecraft.client.renderer.RenderType> renderTypeOptional(net.minecraft.client.renderer.RenderType type) {
        return Optional.of(type);
    }

    /** 1.20.1 {@code MapRenderer.getOrCreateMapInstance(int id, data)}: maps are keyed by a {@code MapId} since 1.20.5. */
    public static net.minecraft.client.gui.MapRenderer.MapInstance mapInstance(net.minecraft.client.gui.MapRenderer renderer, int id, net.minecraft.world.level.saveddata.maps.MapItemSavedData data) {
        return renderer.getOrCreateMapInstance(new net.minecraft.world.level.saveddata.maps.MapId(id), data);
    }
}
