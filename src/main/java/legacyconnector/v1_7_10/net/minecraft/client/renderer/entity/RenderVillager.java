package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import legacyconnector.v1_7_10.net.minecraft.client.model.ModelVillager;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.org.lwjgl.opengl.GL11;

/** Villager renderer (also the base of mods' villager renderers): the profession's registered skin, else the plain villager. */
public class RenderVillager extends RenderLiving {
    private static final ResourceLocation VILLAGER = new ResourceLocation("textures/entity/villager/villager.png");

    protected ModelVillager villagerModel;

    public RenderVillager() {
        super(new ModelVillager(0.0F), 0.5F);
        this.villagerModel = (ModelVillager) mainModel;
    }

    /** 1.7.10's typed overload, the one a mod's subclass overrides to give its villager its own skin. */
    protected ResourceLocation getEntityTexture(legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityVillager villager) {
        return legacyconnector.v1_7_10.cpw.mods.fml.common.registry.VillagerRegistry.getVillagerSkin(villager.getProfession(), VILLAGER);
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityVillager villager ? getEntityTexture(villager) : VILLAGER;
    }

    public void doRender(legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityVillager villager, double x, double y, double z, float yaw, float partialTicks) {
        super.doRender((legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving) villager, x, y, z, yaw, partialTicks);
    }

    @Override
    public void doRender(legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving entity, double x, double y, double z, float yaw, float partialTicks) {
        if (entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityVillager villager) doRender(villager, x, y, z, yaw, partialTicks);
        else super.doRender(entity, x, y, z, yaw, partialTicks);
    }

    protected int shouldRenderPass(legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityVillager villager, int pass, float partialTicks) {
        return -1;
    }

    @Override
    protected int shouldRenderPass(legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase entity, int pass, float partialTicks) {
        return entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityVillager villager ? shouldRenderPass(villager, pass, partialTicks) : -1;
    }

    protected void renderEquippedItems(legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityVillager villager, float partialTicks) {
        super.renderEquippedItems(villager, partialTicks);
    }

    @Override
    protected void renderEquippedItems(legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase entity, float partialTicks) {
        if (entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityVillager villager) renderEquippedItems(villager, partialTicks);
        else super.renderEquippedItems(entity, partialTicks);
    }

    /** A little smaller than its model; a child half of that, with half the shadow. */
    protected void preRenderCallback(legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityVillager villager, float partialTicks) {
        float scale = 0.9375F;
        if (villager.getGrowingAge() < 0) {
            scale = (float) (scale * 0.5D);
            shadowSize = 0.25F;
        } else {
            shadowSize = 0.5F;
        }
        GL11.glScalef(scale, scale, scale);
    }

    @Override
    protected void preRenderCallback(legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase entity, float partialTicks) {
        if (entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityVillager villager) preRenderCallback(villager, partialTicks);
        else super.preRenderCallback(entity, partialTicks);
    }
}
