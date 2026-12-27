package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import legacyconnector.v1_12_2.net.minecraft.client.model.ModelHorse;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.GlStateManager;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.AbstractHorse;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityDonkey;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityMule;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntitySkeletonHorse;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityZombieHorse;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import org.kylebeep.legacyconnector.v1_12_2.client.DrawOnly1122;

/**
 * 1.12.2 renderer of donkeys, mules, skeleton and zombie horses, in the size it is made with. The game's own pictures of them have had another layout since
 * 1.14, so a horse that wears one is drawn by the game ({@link DrawOnly1122#standIn}); a mod's own picture goes on the 1.12 model.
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
    public void doRender(AbstractHorse entity, double x, double y, double z, float entityYaw, float partialTicks) {
        var type = mcc$typeOf(getEntityTexture(entity));
        if (type == null || !mcc$asTheGames(entity, type, x, y, z, entityYaw, partialTicks)) super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    /** Whose picture it is, or null for a mod's. */
    private static EntityType<?> mcc$typeOf(ResourceLocation texture) {
        return texture == DONKEY ? EntityType.DONKEY : texture == MULE ? EntityType.MULE : texture == ZOMBIE ? EntityType.ZOMBIE_HORSE
                : texture == SKELETON ? EntityType.SKELETON_HORSE : null;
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
