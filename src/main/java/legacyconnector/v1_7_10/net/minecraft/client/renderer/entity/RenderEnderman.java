package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import legacyconnector.v1_7_10.net.minecraft.client.model.ModelEnderman;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityEnderman;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/**
 * 1.7.10's enderman renderer (also the base of mod endermen): the enderman model and texture and the glowing eyes as a render pass; the
 * block it carries. Mod subclasses override the typed {@code getEntityTexture(EntityEnderman)} / {@code shouldRenderPass(EntityEnderman,..)}
 * and call them through {@code super}.
 */
public class RenderEnderman extends RenderLiving {
    private static final ResourceLocation endermanEyesTexture = new ResourceLocation("textures/entity/enderman/enderman_eyes.png");
    private static final ResourceLocation endermanTextures = new ResourceLocation("textures/entity/enderman/enderman.png");

    /** The model of the body and of the eyes, told what the enderman does before each draw. */
    private ModelEnderman endermanModel;
    private java.util.Random rnd = new java.util.Random();

    public RenderEnderman() {
        super(new ModelEnderman(), 0.5F);
        this.endermanModel = (ModelEnderman) mainModel;
        setRenderPassModel(endermanModel);
    }

    protected ResourceLocation getEntityTexture(EntityEnderman enderman) {
        return endermanTextures;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return entity instanceof EntityEnderman enderman ? getEntityTexture(enderman) : endermanTextures;
    }

    /** Pass 0 draws the glowing eyes (additive); pass 1 restores the state. */
    protected int shouldRenderPass(EntityEnderman enderman, int pass, float partialTicks) {
        if (pass == 0) {
            bindTexture(endermanEyesTexture);
            GL11.glEnable(GL11.GL_BLEND);
            GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
            GL11.glDisable(GL11.GL_LIGHTING);
            GL11.glDepthMask(!enderman.isInvisible());
            GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
            return 1;
        }
        if (pass == 1) {
            GL11.glDepthMask(true);
            GL11.glBlendFunc(GL11.GL_SRC_ALPHA, GL11.GL_ONE_MINUS_SRC_ALPHA);
            GL11.glEnable(GL11.GL_LIGHTING);
            GL11.glDisable(GL11.GL_BLEND);
        }
        return -1;
    }

    @Override
    protected int shouldRenderPass(EntityLivingBase entity, int pass, float partialTicks) {
        return entity instanceof EntityEnderman enderman ? shouldRenderPass(enderman, pass, partialTicks) : -1;
    }

    public void doRender(EntityEnderman enderman, double x, double y, double z, float yaw, float partialTicks) {
        endermanModel.isCarrying = mcc$carries(enderman);
        endermanModel.isAttacking = enderman.isScreaming();
        if (enderman.isScreaming()) { // it trembles
            x += rnd.nextGaussian() * 0.02D;
            z += rnd.nextGaussian() * 0.02D;
        }
        super.doRender((legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving) enderman, x, y, z, yaw, partialTicks);
    }

    @Override
    public void doRender(legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving entity, double x, double y, double z, float yaw, float partialTicks) {
        if (entity instanceof EntityEnderman enderman) doRender(enderman, x, y, z, yaw, partialTicks);
        else super.doRender(entity, x, y, z, yaw, partialTicks);
    }

    private static boolean mcc$carries(EntityEnderman enderman) {
        var block = enderman.func_146080_bZ();
        return block != null && block.getMaterial() != legacyconnector.v1_7_10.net.minecraft.block.material.Material.air;
    }

    protected void renderEquippedItems(EntityEnderman enderman, float partialTicks) {
        super.renderEquippedItems(enderman, partialTicks);
        if (!mcc$carries(enderman)) return;
        GL11.glEnable(0x803A); // GL_RESCALE_NORMAL
        GL11.glPushMatrix();
        GL11.glTranslatef(0.0F, 0.6875F, -0.75F);
        GL11.glRotatef(20.0F, 1.0F, 0.0F, 0.0F);
        GL11.glRotatef(45.0F, 0.0F, 1.0F, 0.0F);
        GL11.glScalef(-0.5F, -0.5F, 0.5F);
        int light = enderman.getBrightnessForRender(partialTicks);
        legacyconnector.v1_7_10.net.minecraft.client.renderer.OpenGlHelper.setLightmapTextureCoords(legacyconnector.v1_7_10.net.minecraft.client.renderer.OpenGlHelper.lightmapTexUnit, light % 65536, light / 65536);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        bindTexture(legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.TextureMap.locationBlocksTexture);
        field_147909_c.renderBlockAsItem(enderman.func_146080_bZ(), enderman.getCarryingData(), 1.0F);
        GL11.glPopMatrix();
        GL11.glDisable(0x803A);
    }

    @Override
    protected void renderEquippedItems(legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase entity, float partialTicks) {
        if (entity instanceof EntityEnderman enderman) renderEquippedItems(enderman, partialTicks);
        else super.renderEquippedItems(entity, partialTicks);
    }
}
