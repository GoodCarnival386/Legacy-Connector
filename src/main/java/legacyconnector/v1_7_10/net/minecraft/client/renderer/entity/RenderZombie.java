package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import legacyconnector.v1_7_10.net.minecraft.client.model.ModelBiped;
import legacyconnector.v1_7_10.net.minecraft.client.model.ModelZombie;
import legacyconnector.v1_7_10.net.minecraft.client.model.ModelZombieVillager;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;

/** Zombie renderer (also the base of mod zombie variants). */
public class RenderZombie extends RenderBiped {
    private static final ResourceLocation zombieTextures = new ResourceLocation("textures/entity/zombie/zombie.png");
    protected ModelBiped field_82434_o;
    private ModelZombieVillager zombieVillagerModel;
    protected ModelBiped field_82437_k;
    protected ModelBiped field_82435_l;
    protected ModelBiped field_82436_m;
    protected ModelBiped field_82433_n;

    public RenderZombie() {
        super(new ModelZombie(), 0.5F, 1.0F);
        this.field_82434_o = modelBipedMain;
        this.zombieVillagerModel = new ModelZombieVillager();
    }

    @Override
    protected void func_82421_b() {
        modelArmourChestplate = new ModelZombie(1.0F, true);
        field_82425_h = new ModelZombie(0.5F, true);
        field_82437_k = modelArmourChestplate;
        field_82435_l = field_82425_h;
        field_82436_m = new ModelZombieVillager(1.0F, 0.0F, true);
        field_82433_n = new ModelZombieVillager(0.5F, 0.0F, true);
    }

    /** 1.7.10's {@code func_82427_a}: the models of the mob drawn next, a villager's or the zombie's own. */
    private void func_82427_a(legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityZombie zombie) {
        if (zombie.isVillager()) {
            mainModel = zombieVillagerModel;
            modelArmourChestplate = field_82436_m;
            field_82425_h = field_82433_n;
        } else {
            mainModel = field_82434_o;
            modelArmourChestplate = field_82437_k;
            field_82425_h = field_82435_l;
        }
        modelBipedMain = (ModelBiped) mainModel;
    }

    public void doRender(legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityZombie zombie, double x, double y, double z, float yaw, float partialTicks) {
        func_82427_a(zombie);
        super.doRender((legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving) zombie, x, y, z, yaw, partialTicks);
    }

    @Override
    public void doRender(legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving entity, double x, double y, double z, float yaw, float partialTicks) {
        if (entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityZombie zombie) doRender(zombie, x, y, z, yaw, partialTicks);
        else super.doRender(entity, x, y, z, yaw, partialTicks);
    }

    protected int shouldRenderPass(legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityZombie zombie, int pass, float partialTicks) {
        func_82427_a(zombie);
        return super.shouldRenderPass((legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving) zombie, pass, partialTicks);
    }

    @Override
    protected int shouldRenderPass(legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving entity, int pass, float partialTicks) {
        return entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityZombie zombie ? shouldRenderPass(zombie, pass, partialTicks) : super.shouldRenderPass(entity, pass, partialTicks);
    }

    protected void renderEquippedItems(legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityZombie zombie, float partialTicks) {
        func_82427_a(zombie);
        super.renderEquippedItems((legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving) zombie, partialTicks);
    }

    @Override
    protected void renderEquippedItems(legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving entity, float partialTicks) {
        if (entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityZombie zombie) renderEquippedItems(zombie, partialTicks);
        else super.renderEquippedItems(entity, partialTicks);
    }

    /** A zombie that turns back into a villager shakes. */
    protected void rotateCorpse(legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityZombie zombie, float age, float bodyYaw, float partialTicks) {
        if (zombie.isConverting()) bodyYaw += (float) (Math.cos(legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$ticksExisted(zombie) * 3.25D) * Math.PI * 0.25D);
        super.rotateCorpse((legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase) zombie, age, bodyYaw, partialTicks);
    }

    @Override
    protected void rotateCorpse(legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase entity, float age, float bodyYaw, float partialTicks) {
        if (entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityZombie zombie) rotateCorpse(zombie, age, bodyYaw, partialTicks);
        else super.rotateCorpse(entity, age, bodyYaw, partialTicks);
    }

    private static final ResourceLocation zombieVillagerTextures = new ResourceLocation("textures/entity/zombie/zombie_villager.png");
    /** 1.7.10's zombie pigman sheet is gone; the zombified piglin's is the closest (its head is wider). */
    private static final ResourceLocation zombiePigmanTextures = new ResourceLocation("textures/entity/piglin/zombified_piglin.png");

    /** 1.7.10's typed overload: mods' zombie renderers (Thaumcraft's brainy zombies) override this one, not the EntityLiving bridge. */
    protected ResourceLocation getEntityTexture(legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityZombie zombie) {
        if (zombie instanceof legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityPigZombie) return zombiePigmanTextures;
        return zombie.isVillager() ? zombieVillagerTextures : zombieTextures;
    }

    @Override
    protected ResourceLocation getEntityTexture(legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving entity) {
        return entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityZombie z ? getEntityTexture(z) : zombieTextures;
    }
}
