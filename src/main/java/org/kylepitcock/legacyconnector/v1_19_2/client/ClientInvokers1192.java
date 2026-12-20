package org.kylepitcock.legacyconnector.v1_19_2.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.net.URI;
import net.minecraft.Util;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;

/**
 * Client methods of 1.19.2 that mods reach through their own {@code @Invoker}s and that 1.21.1 removed or reshaped (rows of
 * {@code forward/1.19.2/mc-calls.tsv}): each does what the 1.19.2 method did.
 */
public final class ClientInvokers1192 {
    private ClientInvokers1192() {}

    /** 1.19.2 {@code Screen.openLink(uri)}: the system browser opens the link (1.21.1 asks through a confirm screen built elsewhere). */
    public static void openLink(Screen screen, URI uri) {
        Util.getPlatform().openUri(uri);
    }

    /**
     * 1.19.2 {@code HumanoidArmorLayer.renderModel(poseStack, buffers, light, glint, model, red, green, blue, texture)}: the armour model drawn with the
     * texture, tinted, through the armour foil buffer when it glints (1.21.1 draws the glint in a separate pass and takes a packed colour).
     */
    public static void armorRenderModel(HumanoidArmorLayer<?, ?, ?> layer, PoseStack poseStack, MultiBufferSource buffers, int light, boolean glint, Model model,
            float red, float green, float blue, ResourceLocation texture) {
        VertexConsumer consumer = ItemRenderer.getArmorFoilBuffer(buffers, RenderType.armorCutoutNoCull(texture), glint);
        model.renderToBuffer(poseStack, consumer, light, OverlayTexture.NO_OVERLAY, FastColor.ARGB32.colorFromFloat(1.0F, red, green, blue));
    }
}
