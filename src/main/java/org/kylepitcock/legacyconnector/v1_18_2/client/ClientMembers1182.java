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
}
