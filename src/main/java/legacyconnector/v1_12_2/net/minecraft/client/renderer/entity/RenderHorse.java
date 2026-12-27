package legacyconnector.v1_12_2.net.minecraft.client.renderer.entity;

import java.util.HashMap;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.client.Minecraft;
import legacyconnector.v1_12_2.net.minecraft.client.model.ModelHorse;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.texture.LayeredTexture;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityHorse;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import org.kylebeep.legacyconnector.v1_12_2.client.LegacyEntityRenderer1122;

/**
 * 1.12.2 horse renderer. A vanilla horse (a modern entity) is drawn by the modern renderer; a mod's horse uses the 1.12 model with the pictures the horse
 * names (coat, markings, armour) layered into one texture. The game's own have had another layout since 1.14: old code gets them as sheets of the 1.12
 * model ({@code LegacyHorseSheets}).
 */
public class RenderHorse extends RenderLiving<EntityHorse> {
    private static final Map<String, ResourceLocation> LAYERED_LOCATION_CACHE = new HashMap<>();

    public RenderHorse(RenderManager renderManagerIn) {
        super(renderManagerIn, new ModelHorse(), 0.75F);
    }

    @Override
    public void doRender(EntityHorse entity, double x, double y, double z, float entityYaw, float partialTicks) {
        if (entity.mcc$entity != null && !(entity.mcc$entity instanceof org.kylebeep.legacyconnector.v1_12_2.entity.Host1122)
                && getClass() == RenderHorse.class) {
            LegacyEntityRenderer1122.drawModern(entity.mcc$entity, x, y, z, entityYaw, partialTicks);
            return;
        }
        super.doRender(entity, x, y, z, entityYaw, partialTicks);
    }

    @Override
    protected ResourceLocation getEntityTexture(EntityHorse entity) {
        String key = entity.getHorseTexture();
        synchronized (LAYERED_LOCATION_CACHE) {
            ResourceLocation location = LAYERED_LOCATION_CACHE.get(key);
            if (location == null) {
                // a name of our own: the key ends in the armour's path, which may hold a colon
                location = new ResourceLocation("legacyconnector", "horse/" + LAYERED_LOCATION_CACHE.size());
                Minecraft.getMinecraft().getTextureManager().loadTexture(location, new LayeredTexture(entity.getVariantTexturePaths()));
                LAYERED_LOCATION_CACHE.put(key, location);
            }
            return location;
        }
    }
}
