package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelVex;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityVex;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/**
 * 1.12.2 vex renderer: the winged biped, 0.4 times its size, with another picture while it charges. The game's vex pictures belong to its new model since
 * 1.19.3; old code gets them as sheets of this one ({@code LegacyEntityTextures.vex}).
 */
public class RenderVex extends RenderBiped<EntityVex> {
    private static final ResourceLocation VEX_TEXTURE = new ResourceLocation("textures/entity/illager/vex.png");
    private static final ResourceLocation VEX_CHARGING_TEXTURE = new ResourceLocation("textures/entity/illager/vex_charging.png");
    private int modelVersion;

    public RenderVex(RenderManager p_i47190_1_) {
        super(p_i47190_1_, new ModelVex(), 0.3F);
        this.modelVersion = ((ModelVex) this.mainModel).getModelVersion();
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityVex entity) {
        return entity.isCharging() ? VEX_CHARGING_TEXTURE : VEX_TEXTURE;
    }

    @Override
    public void doRender(EntityVex entity, double x, double y, double z, float entityYaw, float partialTicks) {
        if (mainModel instanceof ModelVex vex && vex.getModelVersion() != modelVersion) {
            this.modelVersion = vex.getModelVersion();
            this.mainModel = new ModelVex();
        }
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    @Override
    protected void preRenderCallback(EntityVex entitylivingbaseIn, float partialTickTime) {
        GlStateManager.scale(0.4F, 0.4F, 0.4F);
    }
}
