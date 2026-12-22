package org.kylepitcock.legacyconnector.v1_15_2.world;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.kylepitcock.legacyconnector.v1_15_2.migrate.LegacyDimension1152;
import org.kylepitcock.legacyconnector.v1_15_2.migrate.LegacyDimensionType1152;

/**
 * How the client draws a 1.15 mod's dimension: 1.15 asked the {@code Dimension} for the fog colour, the fog, the sunrise, the clouds and whether to draw a
 * sky (only a natural dimension had one); 1.21.1 asks the effects named by the dimension type, which has the dimension's id
 * ({@link ModDimensions1152}).
 */
public final class DimensionEffects1152 extends DimensionSpecialEffects {
    private static final java.util.Map<ResourceLocation, DimensionSpecialEffects> MADE = new java.util.concurrent.ConcurrentHashMap<>();
    private final LegacyDimension1152 dimension;

    private DimensionEffects1152(LegacyDimension1152 dimension) {
        super(dimension.getCloudHeight(), dimension.hasGround(), dimension.isNaturalDimension() ? SkyType.NORMAL : SkyType.NONE, false, false);
        this.dimension = dimension;
    }

    /** The effects of the mod dimension {@code id} the client is in, or null (not a mod's dimension, or it failed). */
    public static DimensionSpecialEffects of(ResourceLocation id) {
        if (id == null || !LegacyDimensionType1152.anyOfMods() || !LegacyDimensionType1152.ofMods().containsKey(id)) return null;
        var level = Minecraft.getInstance().level;
        LegacyDimension1152 dimension = level != null && level.dimension().location().equals(id) ? LegacyDimension1152.ofMod(level) : null;
        if (dimension == null) return MADE.get(id);
        DimensionSpecialEffects known = MADE.get(id);
        if (known instanceof DimensionEffects1152 e && e.dimension == dimension) return known;
        try {
            DimensionSpecialEffects made = new DimensionEffects1152(dimension);
            MADE.put(id, made);
            RenderHandlers1152.apply(dimension, made);
            return made;
        } catch (RuntimeException | LinkageError e) {
            return null;
        }
    }

    @Override
    public float[] getSunriseColor(float timeOfDay, float partialTicks) {
        return dimension.getSunriseColor(timeOfDay, partialTicks);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 biomeFog, float brightness) {
        var level = dimension.getWorld();
        Vec3 color = level == null ? null : dimension.getFogColor(level.getTimeOfDay(1.0F), 1.0F);
        return color == null ? biomeFog : color;
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return dimension.isFoggyAt(x, z);
    }
}
