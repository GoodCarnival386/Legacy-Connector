package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorMaterial;

/**
 * Forge 1.20.1's {@code IForgeItem.getArmorTexture(stack, entity, slot, String type)} override, reached from NeoForge 1.21.1's
 * {@code IItemExtension.getArmorTexture(stack, entity, slot, ArmorMaterial.Layer, boolean innerModel)} through the bridge row of
 * {@code mc-bridges.tsv}: the 1.21.1 armour layer never calls the old method, so without the bridge the item's own texture was never asked for.
 */
public final class ArmorTextureCompat {
    private ArmorTextureCompat() {
    }

    /** The 1.20.1 {@code type} argument: "overlay" for a material's overlay layer (the dyed leather overlay), null for the base layer. */
    public static String layerType(ArmorMaterial.Layer layer) {
        return layer != null && layer.texture(false).getPath().endsWith("_overlay.png") ? "overlay" : null;
    }

    /** The old answer as the new one: a texture path ({@code "modid:textures/..."}); null keeps the material's own texture, as in 1.20.1. */
    public static ResourceLocation location(String texture) {
        return texture == null || texture.isEmpty() ? null : ResourceLocation.tryParse(texture);
    }
}
