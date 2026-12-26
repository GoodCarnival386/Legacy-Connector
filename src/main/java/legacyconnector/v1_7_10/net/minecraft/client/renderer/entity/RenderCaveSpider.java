package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/** 1.7.10's cave spider renderer: the spider at 0.7 times the size with the cave spider texture. */
public class RenderCaveSpider extends RenderSpider {
    private static final ResourceLocation CAVE_SPIDER = new ResourceLocation("textures/entity/spider/cave_spider.png");

    public RenderCaveSpider() {
        this.shadowSize *= 0.7F;
    }

    protected void preRenderCallback(legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityCaveSpider spider, float partialTicks) {
        GL11.glScalef(0.7F, 0.7F, 0.7F);
    }

    /** 1.7.10's typed overload, the one a mod's subclass overrides to give its mob its own skin. */
    protected ResourceLocation getEntityTexture(legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityCaveSpider spider) {
        return CAVE_SPIDER;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityCaveSpider spider ? getEntityTexture(spider) : CAVE_SPIDER;
    }

    @Override
    protected void preRenderCallback(legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase entity, float partialTicks) {
        if (entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityCaveSpider spider) preRenderCallback(spider, partialTicks);
        else GL11.glScalef(0.7F, 0.7F, 0.7F);
    }
}
