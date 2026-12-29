package org.kylebeep.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** A mod's world type finds the other mods' biomes as Biomes O' Plenty does: what the lists hold beyond Forge's own {@code setupBiomes()}. */
class BiomeManagerSetup1165Test {
    @Test
    @SuppressWarnings("unchecked")
    void anotherModsBiomeIsWhatIsLeft() throws Exception {
        Method setup = BiomeManager1165.class.getDeclaredMethod("setupBiomes");
        setup.setAccessible(true);
        List<BiomeManager1165.BiomeEntry>[] own = (List<BiomeManager1165.BiomeEntry>[]) setup.invoke(null);
        assertEquals(BiomeManager1165.BiomeType.values().length, own.length);
        var entry = new BiomeManager1165.BiomeEntry(ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("other", "moor")), 7);
        BiomeManager1165.addBiome(BiomeManager1165.BiomeType.COOL, entry);
        try {
            List<BiomeManager1165.BiomeEntry> left = new ArrayList<>(BiomeManager1165.getBiomes(BiomeManager1165.BiomeType.COOL));
            left.removeAll(own[BiomeManager1165.BiomeType.COOL.ordinal()]);
            assertEquals(List.of(entry), left);
        } finally {
            BiomeManager1165.removeBiome(BiomeManager1165.BiomeType.COOL, entry);
        }
    }
}
