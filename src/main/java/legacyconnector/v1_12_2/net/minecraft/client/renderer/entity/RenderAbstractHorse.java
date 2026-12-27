package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelHorse;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.AbstractHorse;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityDonkey;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityMule;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntitySkeletonHorse;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityZombieHorse;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/**
 * 1.12.2 renderer of donkeys, mules, skeleton and zombie horses, in the size it is made with. The game's own pictures of them have had another layout since
 * 1.14; old code gets them as sheets of the 1.12 model ({@code LegacyHorseSheets}).
 */
public class RenderAbstractHorse extends RenderLiving<AbstractHorse> {
    private static final ResourceLocation DONKEY = new ResourceLocation("textures/entity/horse/donkey.png");
    private static final ResourceLocation MULE = new ResourceLocation("textures/entity/horse/mule.png");
    private static final ResourceLocation ZOMBIE = new ResourceLocation("textures/entity/horse/horse_zombie.png");
    private static final ResourceLocation SKELETON = new ResourceLocation("textures/entity/horse/horse_skeleton.png");
    private final float scale;

    public RenderAbstractHorse(RenderManager renderManagerIn) {
        this(renderManagerIn, 1.0F);
    }

    public RenderAbstractHorse(RenderManager renderManagerIn, float scaleIn) {
        super(renderManagerIn, new ModelHorse(), 0.75F);
        this.scale = scaleIn;
    }

    @Override
    protected void preRenderCallback(AbstractHorse entitylivingbaseIn, float partialTickTime) {
        GlStateManager.scale(scale, scale, scale);
        super.preRenderCallback(entitylivingbaseIn, partialTickTime);
    }

    /** By the horse's class. 1.12.2 knew only the four classes themselves and drew a mod's subclass without a picture; it gets its superclass's here. */
    @Override
    protected ResourceLocation getEntityTexture(AbstractHorse entity) {
        if (entity instanceof EntityDonkey) return DONKEY;
        if (entity instanceof EntityMule) return MULE;
        if (entity instanceof EntityZombieHorse) return ZOMBIE;
        return entity instanceof EntitySkeletonHorse ? SKELETON : null;
    }
}
