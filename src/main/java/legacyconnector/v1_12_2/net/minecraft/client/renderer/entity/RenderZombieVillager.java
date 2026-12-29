package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelZombieVillager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers.LayerVillagerArmor;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombieVillager;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.12.2 zombie villager renderer: the picture of its profession; it shakes while it is being cured. */
public class RenderZombieVillager extends RenderBiped<EntityZombieVillager> {
    public RenderZombieVillager(RenderManager p_i47186_1_) {
        super(p_i47186_1_, new ModelZombieVillager(), 0.5F);
        addLayer(new LayerVillagerArmor(this));
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityZombieVillager entity) {
        return entity.getForgeProfession().getZombieSkin();
    }

    @Override
    protected void applyRotations(EntityZombieVillager entityLiving, float ageInTicks, float rotationYaw, float partialTicks) {
        if (entityLiving.isConverting()) {
            rotationYaw += (float) (Math.cos((double) Entity.mcc$get$ticksExisted(entityLiving) * 3.25D) * Math.PI * 0.25D);
        }
        super.applyRotations(entityLiving, ageInTicks, rotationYaw, partialTicks);
    }
}
