package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import legacyconnector.v1_7_10.net.minecraft.client.renderer.OpenGlHelper;
import legacyconnector.v1_7_10.net.minecraft.client.model.ModelSpider;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/** Spider renderer (also the base of mod spiders). */
public class RenderSpider extends RenderLiving {
    private static final ResourceLocation spiderEyesTextures = new ResourceLocation("textures/entity/spider_eyes.png");
    private static final ResourceLocation spiderTextures = new ResourceLocation("textures/entity/spider/spider.png");

    public RenderSpider() {
        super(new ModelSpider(), 1.0F);
        setRenderPassModel(new ModelSpider());
    }

    /** Pass 0 draws the glowing eyes. */
    protected int shouldRenderPass(legacyconnector.v1_7_10.net.minecraft.entity.monster.EntitySpider spider, int pass, float partialTicks) {
        if (pass != 0) return -1;
        bindTexture(spiderEyesTextures);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glDisable(GL11.GL_ALPHA_TEST);
        GL11.glBlendFunc(GL11.GL_ONE, GL11.GL_ONE);
        GL11.glDepthMask(!spider.isInvisible());
        OpenGlHelper.setLightmapTextureCoords(OpenGlHelper.lightmapTexUnit, 61680.0F, 0.0F);
        GL11.glColor4f(1.0F, 1.0F, 1.0F, 1.0F);
        return 1;
    }

    @Override
    protected int shouldRenderPass(legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase entity, int pass, float partialTicks) {
        return entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.monster.EntitySpider spider ? shouldRenderPass(spider, pass, partialTicks) : -1;
    }

    /** 1.7.10's typed overload, the one a mod's subclass overrides to give its mob its own skin. */
    protected ResourceLocation getEntityTexture(legacyconnector.v1_7_10.net.minecraft.entity.monster.EntitySpider spider) {
        return spiderTextures;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.monster.EntitySpider spider ? getEntityTexture(spider) : spiderTextures;
    }

    protected float getDeathMaxRotation(legacyconnector.v1_7_10.net.minecraft.entity.monster.EntitySpider spider) {
        return 180.0F;
    }

    /** A dying spider ends on its back. */
    @Override
    protected float getDeathMaxRotation(legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase entity) {
        return entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.monster.EntitySpider spider ? getDeathMaxRotation(spider) : 180.0F;
    }
}
