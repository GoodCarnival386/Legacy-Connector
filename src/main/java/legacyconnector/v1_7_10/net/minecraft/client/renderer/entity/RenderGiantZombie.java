package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import legacyconnector.v1_7_10.net.minecraft.client.model.ModelBase;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/** 1.7.10's giant renderer: a zombie model scaled up ({@code scale}, 6 for the giant). */
public class RenderGiantZombie extends RenderLiving {
    private static final ResourceLocation ZOMBIE = new ResourceLocation("textures/entity/zombie/zombie.png");
    private final float scale;

    public RenderGiantZombie(ModelBase model, float shadowSize, float scale) {
        super(model, shadowSize * scale);
        this.scale = scale;
    }

    protected void preRenderCallback(legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityGiantZombie giant, float partialTicks) {
        GL11.glScalef(scale, scale, scale);
    }

    /** 1.7.10's typed overload, the one a mod's subclass overrides to give its mob its own skin. */
    protected ResourceLocation getEntityTexture(legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityGiantZombie giant) {
        return ZOMBIE;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityGiantZombie giant ? getEntityTexture(giant) : ZOMBIE;
    }

    @Override
    protected void preRenderCallback(legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase entity, float partialTicks) {
        if (entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityGiantZombie giant) preRenderCallback(giant, partialTicks);
        else GL11.glScalef(scale, scale, scale);
    }
}
