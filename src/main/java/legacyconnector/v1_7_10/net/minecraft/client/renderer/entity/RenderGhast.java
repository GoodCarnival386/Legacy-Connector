package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import legacyconnector.v1_7_10.net.minecraft.client.model.ModelGhast;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityGhast;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/** 1.7.10's ghast renderer (also the base of mod ghasts): the ghast model scaled 4.5 times, the shooting face while it attacks. */
public class RenderGhast extends RenderLiving {
    private static final ResourceLocation GHAST = new ResourceLocation("textures/entity/ghast/ghast.png");
    private static final ResourceLocation SHOOTING = new ResourceLocation("textures/entity/ghast/ghast_shooting.png");

    public RenderGhast() {
        super(new ModelGhast(), 0.5F);
    }

    protected ResourceLocation getEntityTexture(EntityGhast ghast) {
        return ghast.func_110182_bF() ? SHOOTING : GHAST;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return entity instanceof EntityGhast ghast ? getEntityTexture(ghast) : GHAST;
    }

    /** 4.5 times the model, stretched and flattened while it takes aim ({@code attackCounter}, which a client only knows when the mob tells it). */
    protected void preRenderCallback(EntityGhast ghast, float partialTicks) {
        float aim = (ghast.prevAttackCounter + (ghast.attackCounter - ghast.prevAttackCounter) * partialTicks) / 20.0F;
        if (aim < 0.0F) aim = 0.0F;
        aim = 1.0F / (aim * aim * aim * aim * aim * 2.0F + 1.0F);
        float tall = (8.0F + aim) / 2.0F;
        float wide = (8.0F + 1.0F / aim) / 2.0F;
        GL11.glScalef(wide, tall, wide);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
    }

    @Override
    protected void preRenderCallback(legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase entity, float partialTicks) {
        if (entity instanceof EntityGhast ghast) preRenderCallback(ghast, partialTicks);
        else GL11.glScalef(4.5F, 4.5F, 4.5F);
    }
}
