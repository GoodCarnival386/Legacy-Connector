package org.kylebeep.legacyconnector.v1_15_2.world;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import org.kylebeep.legacyconnector.v1_15_2.migrate.LegacyDimension1152;
import org.kylebeep.legacyconnector.v1_16_5.client.ICloudRenderHandler1165;
import org.kylebeep.legacyconnector.v1_16_5.client.ISkyRenderHandler1165;
import org.kylebeep.legacyconnector.v1_16_5.client.Sky1165;

/** Client side of a 1.15 dimension's own sky and cloud drawing: its handlers are set on the level's effects, where Forge 36's handlers are ({@link Sky1165}). */
public final class RenderHandlers1152 {
    private RenderHandlers1152() {}

    /** Sets what {@code dimension} draws itself on {@code effects}; a null handler leaves the game's drawing. */
    static void apply(LegacyDimension1152 dimension, DimensionSpecialEffects effects) {
        LegacyRenderHandler1152 sky = dimension.getSkyRenderer();
        Sky1165.setSkyRenderHandler(effects, sky == null ? null : (ISkyRenderHandler1165 & Sky1165.Older) (ticks, partialTicks, pose, level, minecraft) -> {
            if (sky instanceof LegacySkyHandler1152 posed) posed.render(ticks, partialTicks, pose, level, minecraft);
            else sky.render(ticks, partialTicks, level, minecraft);
        });
        LegacyRenderHandler1152 clouds = dimension.getCloudRenderer();
        Sky1165.setCloudRenderHandler(effects, clouds == null ? null
                : (ICloudRenderHandler1165 & Sky1165.Older) (ticks, partialTicks, pose, level, minecraft, x, y, z) -> clouds.render(ticks, partialTicks, level, minecraft));
    }

    /**
     * A mod set a handler on the dimension of a level the client is in. While the level is made its effects are still the game's own, which other levels
     * share: the handler is set once the dimension's effects are ({@link DimensionEffects1152#of}).
     */
    public static void changed(LegacyDimension1152 dimension) {
        if (dimension.getWorld() instanceof net.minecraft.client.multiplayer.ClientLevel level && DimensionEffects1152.isOf(level.effects(), dimension)) apply(dimension, level.effects());
    }
}
