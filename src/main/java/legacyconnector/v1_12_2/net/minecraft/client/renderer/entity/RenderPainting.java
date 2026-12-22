package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.BufferBuilder;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.Tessellator;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.vertex.DefaultVertexFormats;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityPainting;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import org.kylepitcock.legacyconnector.v1_12_2.client.LegacyEntityRenderer1122;
import org.kylepitcock.legacyconnector.v1_12_2.entity.Host1122;
import org.kylepitcock.legacyconnector.v1_7_10.client.PaintingQuads;

/**
 * 1.12.2 painting renderer, for paintings that are not in the world: one a mod made only to draw it (a tile entity renderer's {@code new
 * EntityPainting(mc.world)}, built before a world is open) and mods' subclasses. Paintings of the world are drawn by the modern renderer. The light is
 * the one set by the caller: such a painting stands nowhere, and 1.12 lit it by the block at the entity's position.
 */
public class RenderPainting extends Render<EntityPainting> {
    private static final ResourceLocation KRISTOFFER_PAINTING_TEXTURE = new ResourceLocation("textures/painting/paintings_kristoffer_zetterstrand.png");

    public RenderPainting(RenderManager renderManagerIn) {
        super(renderManagerIn);
    }

    @Override
    public void doRender(EntityPainting entity, double x, double y, double z, float entityYaw, float partialTicks) {
        if (entity.mcc$entity != null && !(entity.mcc$entity instanceof Host1122)) {
            LegacyEntityRenderer1122.drawModern(entity.mcc$entity, x, y, z, entityYaw, partialTicks);
            return;
        }
        EntityPainting.EnumArt art = EntityPainting.mcc$get$art(entity);
        GlStateManager.pushMatrix();
        GlStateManager.translate(x, y, z);
        GlStateManager.rotate(180.0F - entityYaw, 0.0F, 1.0F, 0.0F);
        GlStateManager.enableRescaleNormal();
        bindEntityTexture(entity);
        GlStateManager.scale(0.0625F, 0.0625F, 0.0625F);
        GlStateManager.color(1.0F, 1.0F, 1.0F);
        Tessellator tessellator = Tessellator.getInstance();
        BufferBuilder buffer = tessellator.getBuffer();
        buffer.begin(7, DefaultVertexFormats.POSITION_TEX_NORMAL);
        PaintingQuads.emit(art.sizeX, art.sizeY, art.offsetX, art.offsetY,
                (vx, vy, vz, u, v, nx, ny, nz) -> buffer.pos(vx, vy, vz).tex(u, v).normal(nx, ny, nz).endVertex());
        tessellator.draw();
        GlStateManager.disableRescaleNormal();
        GlStateManager.popMatrix();
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityPainting entity) {
        return KRISTOFFER_PAINTING_TEXTURE;
    }
}
