package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelRenderer;
import legacyconnector.v1_12_2.net.minecraft.client.model.ModelShulker;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.culling.ICamera;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers.LayerRenderer;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityShulker;
import legacyconnector.v1_12_2.net.minecraft.item.EnumDyeColor;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import org.kylebeep.legacyconnector.v1_12_2.client.LegacyEntityRenderer1122;

/**
 * 1.12.2 shulker renderer and its per-colour textures (indexed by dye metadata; mods' shulker-box renderers read them). Vanilla
 * shulkers (modern entities) are drawn by the modern renderer; a mod's shulker uses the shulker model.
 */
public class RenderShulker extends RenderLiving<EntityShulker> {
    public static final ResourceLocation[] SHULKER_ENDERGOLEM_TEXTURE = {
            new ResourceLocation("textures/entity/shulker/shulker_white.png"),
            new ResourceLocation("textures/entity/shulker/shulker_orange.png"),
            new ResourceLocation("textures/entity/shulker/shulker_magenta.png"),
            new ResourceLocation("textures/entity/shulker/shulker_light_blue.png"),
            new ResourceLocation("textures/entity/shulker/shulker_yellow.png"),
            new ResourceLocation("textures/entity/shulker/shulker_lime.png"),
            new ResourceLocation("textures/entity/shulker/shulker_pink.png"),
            new ResourceLocation("textures/entity/shulker/shulker_gray.png"),
            new ResourceLocation("textures/entity/shulker/shulker_light_gray.png"),
            new ResourceLocation("textures/entity/shulker/shulker_cyan.png"),
            new ResourceLocation("textures/entity/shulker/shulker_purple.png"),
            new ResourceLocation("textures/entity/shulker/shulker_blue.png"),
            new ResourceLocation("textures/entity/shulker/shulker_brown.png"),
            new ResourceLocation("textures/entity/shulker/shulker_green.png"),
            new ResourceLocation("textures/entity/shulker/shulker_red.png"),
            new ResourceLocation("textures/entity/shulker/shulker_black.png")};
    private static final ResourceLocation SHULKER_DEFAULT = new ResourceLocation("textures/entity/shulker/shulker.png");

    public RenderShulker(RenderManager manager) {
        super(manager, new ModelShulker(), 0.0F);
        addLayer(new HeadLayer());
    }

    @Override
    public ModelShulker getMainModel() {
        return (ModelShulker) super.getMainModel();
    }

    @Override
    public void doRender(EntityShulker entity, double x, double y, double z, float entityYaw, float partialTicks) {
        if (entity.mcc$entity != null && !(entity.mcc$entity instanceof org.kylebeep.legacyconnector.v1_12_2.entity.Host1122)
                && getClass() == RenderShulker.class) {
            LegacyEntityRenderer1122.drawModern(entity.mcc$entity, x, y, z, entityYaw, partialTicks);
            return;
        }
        int left = entity.getClientTeleportInterp();
        if (left > 0 && entity.isAttachedToBlock()) {
            // on its way from the block it left
            BlockPos to = entity.getAttachmentPos();
            BlockPos from = entity.getOldAttachPos();
            double way = (double) ((float) left - partialTicks) / 6.0D;
            way = way * way;
            x -= (double) (to.getX() - from.getX()) * way;
            y -= (double) (to.getY() - from.getY()) * way;
            z -= (double) (to.getZ() - from.getZ()) * way;
        }
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    @Override
    public boolean shouldRender(EntityShulker livingEntity, ICamera camera, double camX, double camY, double camZ) {
        if (super.shouldRender(livingEntity, camera, camX, camY, camZ)) return true;
        if (livingEntity.getClientTeleportInterp() <= 0 || !livingEntity.isAttachedToBlock()) return false;
        BlockPos from = livingEntity.getOldAttachPos();
        BlockPos to = livingEntity.getAttachmentPos();
        return camera == null || camera.isBoundingBoxInFrustum(new AxisAlignedBB((double) from.getX(), (double) from.getY(), (double) from.getZ(),
                (double) to.getX(), (double) to.getY(), (double) to.getZ()));
    }

    /** Turned so that it stands on the side it is attached to. */
    @Override
    protected void applyRotations(EntityShulker entityLiving, float ageInTicks, float rotationYaw, float partialTicks) {
        super.applyRotations(entityLiving, ageInTicks, rotationYaw, partialTicks);
        switch (entityLiving.getAttachmentFacing()) {
            case EAST -> {
                GlStateManager.translate(0.5F, 0.5F, 0.0F);
                GlStateManager.rotate(90.0F, 1.0F, 0.0F, 0.0F);
                GlStateManager.rotate(90.0F, 0.0F, 0.0F, 1.0F);
            }
            case WEST -> {
                GlStateManager.translate(-0.5F, 0.5F, 0.0F);
                GlStateManager.rotate(90.0F, 1.0F, 0.0F, 0.0F);
                GlStateManager.rotate(-90.0F, 0.0F, 0.0F, 1.0F);
            }
            case NORTH -> {
                GlStateManager.translate(0.0F, 0.5F, -0.5F);
                GlStateManager.rotate(90.0F, 1.0F, 0.0F, 0.0F);
            }
            case SOUTH -> {
                GlStateManager.translate(0.0F, 0.5F, 0.5F);
                GlStateManager.rotate(90.0F, 1.0F, 0.0F, 0.0F);
                GlStateManager.rotate(180.0F, 0.0F, 0.0F, 1.0F);
            }
            case UP -> {
                GlStateManager.translate(0.0F, 1.0F, 0.0F);
                GlStateManager.rotate(180.0F, 1.0F, 0.0F, 0.0F);
            }
            default -> { }
        }
    }

    @Override
    protected void preRenderCallback(EntityShulker entitylivingbaseIn, float partialTickTime) {
        GlStateManager.scale(0.999F, 0.999F, 0.999F);
    }

    /** The head in the shell: it looks around in the world's directions, whatever side the shell stands on. */
    private final class HeadLayer implements LayerRenderer<EntityShulker> {
        @Override
        public void doRenderLayer(EntityShulker entity, float limbSwing, float limbSwingAmount, float partialTicks, float ageInTicks, float netHeadYaw,
                float headPitch, float scale) {
            GlStateManager.pushMatrix();
            switch (entity.getAttachmentFacing()) {
                case EAST -> {
                    GlStateManager.rotate(90.0F, 0.0F, 0.0F, 1.0F);
                    GlStateManager.rotate(90.0F, 1.0F, 0.0F, 0.0F);
                    GlStateManager.translate(1.0F, -1.0F, 0.0F);
                    GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
                }
                case WEST -> {
                    GlStateManager.rotate(-90.0F, 0.0F, 0.0F, 1.0F);
                    GlStateManager.rotate(90.0F, 1.0F, 0.0F, 0.0F);
                    GlStateManager.translate(-1.0F, -1.0F, 0.0F);
                    GlStateManager.rotate(180.0F, 0.0F, 1.0F, 0.0F);
                }
                case NORTH -> {
                    GlStateManager.rotate(90.0F, 1.0F, 0.0F, 0.0F);
                    GlStateManager.translate(0.0F, -1.0F, -1.0F);
                }
                case SOUTH -> {
                    GlStateManager.rotate(180.0F, 0.0F, 0.0F, 1.0F);
                    GlStateManager.rotate(90.0F, 1.0F, 0.0F, 0.0F);
                    GlStateManager.translate(0.0F, -1.0F, 1.0F);
                }
                case UP -> {
                    GlStateManager.rotate(180.0F, 1.0F, 0.0F, 0.0F);
                    GlStateManager.translate(0.0F, -2.0F, 0.0F);
                }
                default -> { }
            }
            ModelRenderer head = getMainModel().head;
            head.rotateAngleY = netHeadYaw * 0.017453292F;
            head.rotateAngleX = headPitch * 0.017453292F;
            bindTexture(getEntityTexture(entity));
            head.render(scale);
            GlStateManager.popMatrix();
        }

        @Override
        public boolean shouldCombineTextures() {
            return false;
        }
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityShulker entity) {
        EnumDyeColor color = entity.getColor();
        return color == null ? SHULKER_DEFAULT : SHULKER_ENDERGOLEM_TEXTURE[color.getMetadata()];
    }
}
