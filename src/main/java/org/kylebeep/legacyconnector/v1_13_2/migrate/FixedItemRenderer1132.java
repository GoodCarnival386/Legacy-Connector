package org.kylebeep.legacyconnector.v1_13_2.migrate;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** 1.13's {@code RenderSprite(manager, item, itemRenderer)}: always the one item it was made with. 1.14 asks the entity, which a 1.13 projectile cannot answer. */
public class FixedItemRenderer1132<T extends Entity & ItemSupplier> extends ThrownItemRenderer<T> {
    private final ItemStack stack;
    private final ItemRenderer items;

    private FixedItemRenderer1132(EntityRendererProvider.Context context, ItemStack stack) {
        super(context);
        this.stack = stack;
        this.items = context.getItemRenderer();
    }

    @SuppressWarnings({"rawtypes"})
    public static ThrownItemRenderer create(EntityRenderDispatcher dispatcher, Item item, ItemRenderer items) {
        return new FixedItemRenderer1132(org.kylebeep.legacyconnector.v1_16_5.migrate.Render1165.entityContext(dispatcher), new ItemStack(item));
    }

    @Override
    public void render(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(entityRenderDispatcher.cameraOrientation());
        items.renderStatic(stack, ItemDisplayContext.GROUND, light, OverlayTexture.NO_OVERLAY, pose, buffers, entity.level(), entity.getId());
        pose.popPose();
    }
}
