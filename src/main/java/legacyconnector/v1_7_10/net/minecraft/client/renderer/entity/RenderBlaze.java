package legacyconnector.v1_7_10.net.minecraft.client.renderer.entity;

import legacyconnector.v1_7_10.net.minecraft.client.model.ModelBlaze;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;

/** 1.7.10's blaze renderer (also the base of mod fire mobs): the blaze model and texture, a 0.5 shadow. */
public class RenderBlaze extends RenderLiving {
    private static final ResourceLocation blazeTextures = new ResourceLocation("textures/entity/blaze.png");

    /** The version of the model in use: another one is made when it changes. */
    private int field_77068_a;

    public RenderBlaze() {
        super(new ModelBlaze(), 0.5F);
        this.field_77068_a = ((ModelBlaze) mainModel).func_78104_a();
    }

    /** 1.7.10's typed overload, the one a mod's subclass overrides to give its mob its own skin. */
    protected ResourceLocation getEntityTexture(legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityBlaze blaze) {
        return blazeTextures;
    }

    @Override
    protected ResourceLocation getEntityTexture(Entity entity) {
        return entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityBlaze blaze ? getEntityTexture(blaze) : blazeTextures;
    }

    public void doRender(legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityBlaze blaze, double x, double y, double z, float yaw, float partialTicks) {
        if (mainModel instanceof ModelBlaze model && model.func_78104_a() != field_77068_a) {
            field_77068_a = model.func_78104_a();
            mainModel = new ModelBlaze();
        }
        super.doRender((legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving) blaze, x, y, z, yaw, partialTicks);
    }

    @Override
    public void doRender(legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving entity, double x, double y, double z, float yaw, float partialTicks) {
        if (entity instanceof legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityBlaze blaze) doRender(blaze, x, y, z, yaw, partialTicks);
        else super.doRender(entity, x, y, z, yaw, partialTicks);
    }
}
