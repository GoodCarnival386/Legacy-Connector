package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelZombie;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers.LayerBipedArmor;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.entity.layers.LayerHeldItem;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityGiantZombie;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/** 1.12.2 giant renderer: the zombie with its armour and held item, in the size it is made with (six times). */
public class RenderGiantZombie extends RenderLiving<EntityGiantZombie> {
    private static final ResourceLocation ZOMBIE_TEXTURES = new ResourceLocation("textures/entity/zombie/zombie.png");
    private final float scale;

    public RenderGiantZombie(RenderManager renderManagerIn, float scaleIn) {
        super(renderManagerIn, new ModelZombie(), 0.5F * scaleIn);
        this.scale = scaleIn;
        addLayer(new LayerHeldItem(this));
        addLayer(new LayerBipedArmor(this) {
            @Override
            protected void initArmor() {
                this.modelLeggings = new ModelZombie(0.5F, true);
                this.modelArmor = new ModelZombie(1.0F, true);
            }
        });
    }

    @Override
    public void transformHeldFull3DItemLayer() {
        GlStateManager.translate(0.0F, 0.1875F, 0.0F);
    }

    @Override
    protected void preRenderCallback(EntityGiantZombie entitylivingbaseIn, float partialTickTime) {
        GlStateManager.scale(scale, scale, scale);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityGiantZombie entity) {
        return ZOMBIE_TEXTURES;
    }
}
