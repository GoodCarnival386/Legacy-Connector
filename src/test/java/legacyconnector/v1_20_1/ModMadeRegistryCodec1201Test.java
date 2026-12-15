package legacyconnector.v1_20_1;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A codec registered into a registry a mod created keeps its identity (the mod's dispatch codecs encode that object as the key); only Minecraft's and
 * NeoForge's registries of map codecs get the MapCodec inside it.
 */
class ModMadeRegistryCodec1201Test {
    private static ResourceKey<?> key(String id) {
        return ResourceKey.createRegistryKey(ResourceLocation.parse(id));
    }

    @Test
    void onlyRegistriesOutsideTheGameAndLoaderAreModMade() {
        assertTrue(ForgeApi1201.modMadeRegistry(key("byg:blending_function")));
        assertFalse(ForgeApi1201.modMadeRegistry(key("minecraft:worldgen/biome_source")));
        assertFalse(ForgeApi1201.modMadeRegistry(key("neoforge:global_loot_modifier_serializers")));
    }
}
