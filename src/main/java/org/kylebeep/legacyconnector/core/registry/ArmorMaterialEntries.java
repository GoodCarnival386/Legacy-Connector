package org.kylebeep.legacyconnector.core.registry;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ArmorMaterial;

/**
 * The armour materials the layer makes for legacy armour, as entries of {@code minecraft:armor_material}. 1.21.1 takes every material to be registered: a
 * native mod asks any armour item for its material's key and looks the key up. The id has to come out the same on a client and a dedicated server (the
 * registry is compared when they join), so it may not depend on anything only one side has.
 */
public final class ArmorMaterialEntries {
    private ArmorMaterialEntries() {}

    /**
     * Registers {@code material} as {@code wanted}, or as {@code wanted_2}, {@code wanted_3}, ... when taken (items are made in the same order on both sides).
     * With the registry closed (no item can be made then) the answer is a holder outside it.
     */
    public static synchronized Holder<ArmorMaterial> register(ResourceLocation wanted, ArmorMaterial material) {
        ResourceLocation id = wanted;
        for (int n = 2; BuiltInRegistries.ARMOR_MATERIAL.containsKey(id); n++) id = wanted.withSuffix("_" + n);
        try {
            return Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL, id, material);
        } catch (IllegalStateException closed) {
            org.slf4j.LoggerFactory.getLogger("Legacy Connector").debug("Armor material {} was made after the registry closed: {}", id, closed.getMessage());
            return Holder.direct(material);
        }
    }
}
