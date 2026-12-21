package org.kylepitcock.legacyconnector.v1_18_2.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.server.packs.resources.ResourceManager;

/** Client members 1.19 or later changed (forward stage B, mc-calls.tsv): the arguments 1.21.1 added come from the running game. */
public final class ClientMembers1182 {
    private ClientMembers1182() {}

    /** {@code new EntityRendererProvider.Context(dispatcher, items, resources, models, font)}: 1.19 added the block renderer and the hand renderer. */
    public static EntityRendererProvider.Context entityContext(EntityRenderDispatcher dispatcher, ItemRenderer items, ResourceManager resources,
            EntityModelSet models, Font font) {
        Minecraft mc = Minecraft.getInstance();
        return new EntityRendererProvider.Context(dispatcher, items, mc.getBlockRenderer(), mc.gameRenderer.itemInHandRenderer, resources, models, font);
    }

    /** {@code new BlockEntityRendererProvider.Context(dispatcher, blocks, models, font)}: 1.19 added the item and entity renderers. */
    public static BlockEntityRendererProvider.Context blockEntityContext(BlockEntityRenderDispatcher dispatcher, BlockRenderDispatcher blocks,
            EntityModelSet models, Font font) {
        Minecraft mc = Minecraft.getInstance();
        return new BlockEntityRendererProvider.Context(dispatcher, blocks, mc.getItemRenderer(), mc.getEntityRenderDispatcher(), models, font);
    }

    /** Forge 40's {@code putBulkData(pose, quad, r, g, b, light, overlay, readExistingColor)}: opaque (alpha 1), as Forge 40 passed it on. */
    public static void putBulkData(VertexConsumer consumer, PoseStack.Pose pose, BakedQuad quad, float red, float green, float blue, int light, int overlay,
            boolean readExistingColor) {
        consumer.putBulkData(pose, quad, red, green, blue, 1.0F, light, overlay, readExistingColor);
    }

    /** A read of 1.18.2's {@code ItemFrameRenderer.minecraft} (1.19 dropped the field): the client. */
    public static net.minecraft.client.Minecraft itemFrameMinecraft(net.minecraft.client.renderer.entity.ItemFrameRenderer<?> renderer) {
        return net.minecraft.client.Minecraft.getInstance();
    }

    /**
     * 1.18's {@code Sheets.createBannerMaterial(pattern)} / {@code createShieldMaterial(pattern)}: the material of the pattern's banner or shield texture
     * on the banner or shield sheet, as 1.21.1's {@code Sheets.getBannerMaterial} builds it from the pattern's asset id (a mod that fills the material
     * maps itself, Twilight Forest for its patterns, gets the material 1.21.1 would look up).
     */
    public static net.minecraft.client.resources.model.Material bannerMaterial(net.minecraft.world.level.block.entity.BannerPattern pattern) {
        return new net.minecraft.client.resources.model.Material(net.minecraft.client.renderer.Sheets.BANNER_SHEET,
                org.kylepitcock.legacyconnector.v1_16_5.migrate.Banners1165.location(pattern, true));
    }

    public static net.minecraft.client.resources.model.Material shieldMaterial(net.minecraft.world.level.block.entity.BannerPattern pattern) {
        return new net.minecraft.client.resources.model.Material(net.minecraft.client.renderer.Sheets.SHIELD_SHEET,
                org.kylepitcock.legacyconnector.v1_16_5.migrate.Banners1165.location(pattern, false));
    }

    /**
     * 1.17-1.18 {@code Gui.renderSlot(x, y, partialTick, player, stack, seed)} (private, widened by mods' access transformers to draw a hotbar-style
     * slot of their own): the item with its pick-up bounce, then its count and durability bar. 1.21.1's takes a {@code GuiGraphics} and a delta
     * tracker; this draws the same way through the frame's graphics, with the bounce on the model-view matrix as 1.18 put it.
     */
    public static void renderSlot(net.minecraft.client.gui.Gui gui, int x, int y, float partialTick, net.minecraft.world.entity.player.Player player,
            net.minecraft.world.item.ItemStack stack, int seed) {
        if (stack.isEmpty()) return;
        float pop = stack.getPopTime() - partialTick;
        org.joml.Matrix4fStack view = com.mojang.blaze3d.systems.RenderSystem.getModelViewStack();
        if (pop > 0.0F) {
            float scale = 1.0F + pop / 5.0F;
            view.pushMatrix();
            view.translate(x + 8, y + 12, 0.0F);
            view.scale(1.0F / scale, (scale + 1.0F) / 2.0F, 1.0F);
            view.translate(-(x + 8), -(y + 12), 0.0F);
        }
        try {
            org.kylepitcock.legacyconnector.v1_19_2.migrate.Gui1192.renderAndDecorateItem(Minecraft.getInstance().getItemRenderer(), player, stack, x, y, seed);
        } finally {
            if (pop > 0.0F) {
                view.popMatrix();
                com.mojang.blaze3d.systems.RenderSystem.applyModelViewMatrix();
            }
        }
        Minecraft mc = Minecraft.getInstance();
        org.kylepitcock.legacyconnector.v1_19_2.migrate.Gui1192.renderGuiItemDecorations(mc.getItemRenderer(), mc.font, stack, x, y);
    }
}
