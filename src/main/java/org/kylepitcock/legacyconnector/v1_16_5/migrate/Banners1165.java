package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.client.Minecraft;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BannerPattern;

/**
 * 1.16's {@code BannerPattern} enum members (forward stage A1). Banner patterns are a data registry since 1.20.5: the patterns are the ones of
 * the level the client is in, none before a world is open (a mod reading them while models load gets an empty list, as there are none to draw).
 */
public final class Banners1165 {
    private Banners1165() {}

    /** {@code BannerPattern.values()}. */
    public static BannerPattern[] values() {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc != null && mc.level != null) {
                Registry<BannerPattern> registry = mc.level.registryAccess().registryOrThrow(Registries.BANNER_PATTERN);
                return registry.stream().toArray(BannerPattern[]::new);
            }
        } catch (RuntimeException | LinkageError ignored) {
            // a dedicated server, or no registry yet: no patterns
        }
        return new BannerPattern[0];
    }

    /** {@code BannerPattern.getFilename()}: the texture name (1.21.1's asset id path). */
    public static String getFilename(BannerPattern pattern) {
        return pattern.assetId().getPath();
    }

    /** {@code BannerPattern.location(banner)}: the banner or shield texture of the pattern. */
    public static ResourceLocation location(BannerPattern pattern, boolean banner) {
        ResourceLocation id = pattern.assetId();
        return ResourceLocation.fromNamespaceAndPath(id.getNamespace(), "entity/" + (banner ? "banner/" : "shield/") + id.getPath());
    }
}
