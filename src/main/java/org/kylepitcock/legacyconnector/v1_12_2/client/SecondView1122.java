package org.kylepitcock.legacyconnector.v1_12_2.client;

/** 1.12.2's {@code EntityRenderer.renderWorld} as a second view: the render view entity's view into the framebuffer legacy code bound. */
public final class SecondView1122 {
    private SecondView1122() {}

    public static void renderWorld(float partialTicks) {
        var mc = net.minecraft.client.Minecraft.getInstance();
        var camera = mc.getCameraEntity();
        if (camera == null) camera = mc.player;
        org.kylepitcock.legacyconnector.client.SecondWorldView.renderWorld(camera, partialTicks,
                legacyconnector.v1_12_2.net.minecraft.client.shader.Framebuffer.mcc$boundTarget());
    }
}
