package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import legacyconnector.v1_7_10.net.minecraft.client.model.ModelBase;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/** 1.7.10's mooshroom renderer (also the base of mod cow variants), with two mushrooms on the back and one on the head. */
public class RenderMooshroom extends RenderLiving {
    private static final ResourceLocation mooshroomTextures = new ResourceLocation("textures/entity/cow/mooshroom.png");

    public RenderMooshroom(ModelBase model, float shadowSize) {
        super(model, shadowSize);
    }

    /** 1.7.10's typed overload, the one a mod's subclass overrides to give its mob its own skin. */
    protected ResourceLocation getEntityTexture(legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityMooshroom mooshroom) {
        return mooshroomTextures;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityMooshroom mooshroom ? getEntityTexture(mooshroom) : mooshroomTextures;
    }

    public void doRender(legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityMooshroom mooshroom, double x, double y, double z, float yaw, float partialTicks) {
        super.doRender((legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving) mooshroom, x, y, z, yaw, partialTicks);
    }

    @Override
    public void doRender(legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving entity, double x, double y, double z, float yaw, float partialTicks) {
        if (entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityMooshroom mooshroom) doRender(mooshroom, x, y, z, yaw, partialTicks);
        else super.doRender(entity, x, y, z, yaw, partialTicks);
    }

    protected void renderEquippedItems(legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityMooshroom mooshroom, float partialTicks) {
        super.renderEquippedItems(mooshroom, partialTicks);
        if (mooshroom.isChild()) return;
        var mushroom = legacyconnector.v1_7_10.net.minecraft.init.Blocks.red_mushroom;
        bindTexture(legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.TextureMap.locationBlocksTexture);
        GL11.glEnable(GL11.GL_CULL_FACE);
        GL11.glPushMatrix();
        GL11.glScalef(1.0F, -1.0F, 1.0F);
        GL11.glTranslatef(0.2F, 0.4F, 0.5F);
        GL11.glRotatef(42.0F, 0.0F, 1.0F, 0.0F);
        field_147909_c.renderBlockAsItem(mushroom, 0, 1.0F);
        GL11.glTranslatef(0.1F, 0.0F, -0.6F);
        GL11.glRotatef(42.0F, 0.0F, 1.0F, 0.0F);
        field_147909_c.renderBlockAsItem(mushroom, 0, 1.0F);
        GL11.glPopMatrix();
        GL11.glPushMatrix();
        ((legacyconnector.v1_7_10.net.minecraft.client.model.ModelQuadruped) mainModel).head.postRender(0.0625F);
        GL11.glScalef(1.0F, -1.0F, 1.0F);
        GL11.glTranslatef(0.0F, 0.75F, -0.2F);
        GL11.glRotatef(12.0F, 0.0F, 1.0F, 0.0F);
        field_147909_c.renderBlockAsItem(mushroom, 0, 1.0F);
        GL11.glPopMatrix();
        GL11.glDisable(GL11.GL_CULL_FACE);
    }

    @Override
    protected void renderEquippedItems(legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase entity, float partialTicks) {
        if (entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityMooshroom mooshroom) renderEquippedItems(mooshroom, partialTicks);
        else super.renderEquippedItems(entity, partialTicks);
    }
}
