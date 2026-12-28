package org.kylebeep.legacyconnector.v1_13_2.client;

import com.mojang.blaze3d.platform.TextureUtil;
import java.util.ArrayDeque;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleEngine;
import net.minecraft.util.Mth;

/** 1.13.2 members of the client which later versions dropped or changed. */
public final class ClientGaps1132 {
    private ClientGaps1132() {}

    // 1.13's ActiveRenderInfo held the camera's turn as five factors, which a mod's own particles build their quads from. The camera of today turns
    // itself in the front view already, so its angles need no flip.

    /** The factors a mod worked out itself, and the frame it did it in: x, xz, z, yz, xy. The game worked them out anew for each frame. */
    private static float[] own;
    private static long ownFrame;

    /** {@code ActiveRenderInfo.updateRenderInfo(player, front, partialTicks)}: the factors for the look of that player. */
    public static void updateRenderInfo(net.minecraft.world.entity.player.Player player, boolean front, float partialTicks) {
        own = factors(player.getYRot(), player.getXRot(), front);
        ownFrame = Minecraft.getInstance().getFrameTimeNs();
    }

    static float[] factors(float yaw, float pitch, boolean front) {
        int turn = front ? -1 : 1;
        float x = Mth.cos(yaw * Mth.DEG_TO_RAD) * turn, z = Mth.sin(yaw * Mth.DEG_TO_RAD) * turn, up = Mth.sin(pitch * Mth.DEG_TO_RAD);
        return new float[] {x, Mth.cos(pitch * Mth.DEG_TO_RAD), z, -z * up * turn, x * up * turn};
    }

    private static float factor(int which) {
        if (own != null && ownFrame == Minecraft.getInstance().getFrameTimeNs()) return own[which];
        return factors(camera().getYRot(), camera().getXRot(), false)[which];
    }

    /** {@code MainWindow.func_198078_c(guiScale)}: the scale the window comes to with that setting; the game asked for the font's setting itself. */
    public static int guiScale(com.mojang.blaze3d.platform.Window window, int setting) {
        return window.calculateScale(setting, Minecraft.getInstance().isEnforceUnicode());
    }

    /** {@code ModelBook.render(entity, ...)}: the entity was not read. */
    public static void renderBook(net.minecraft.client.model.BookModel model, net.minecraft.world.entity.Entity entity, float a, float b, float c, float d, float e, float scale) {
        org.kylebeep.legacyconnector.v1_14_4.migrate.Model1144.renderBook(model, a, b, c, d, e, scale);
    }

    private static Camera camera() {
        return Minecraft.getInstance().gameRenderer.getMainCamera();
    }

    public static float rotationX() {
        return factor(0);
    }

    public static float rotationXZ() {
        return factor(1);
    }

    public static float rotationZ() {
        return factor(2);
    }

    public static float rotationYZ() {
        return factor(3);
    }

    public static float rotationXY() {
        return factor(4);
    }

    /** {@code TextureUtil.allocateTexture(id, width, height)}. */
    public static void allocateTexture(int id, int width, int height) {
        TextureUtil.prepareImage(id, width, height);
    }

    /**
     * {@code particleManager.fxLayers}: the living particles, as one layer of one depth. A copy made at the call, for reading them; particles are
     * still added through the manager.
     */
    @SuppressWarnings("unchecked")
    public static ArrayDeque<Particle>[][] particles(ParticleEngine engine) {
        ArrayDeque<Particle> all = new ArrayDeque<>();
        engine.particles.values().forEach(all::addAll);
        return (ArrayDeque<Particle>[][]) new ArrayDeque<?>[][] {{all}};
    }
}
