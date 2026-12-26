package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import legacyconnector.v1_12_2.net.minecraft.potion.PotionType;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.ForgeRegistries;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry.VillagerRegistry;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The game's professions and potion types are in Forge's registries for the first mod that asks, with nothing else of the layer run before. */
class VanillaProfessions1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theLibrarianIsThereWithItsCareers() {
        var librarian = (VillagerRegistry.VillagerProfession) ForgeRegistries.VILLAGER_PROFESSIONS.getValue(new ResourceLocation("librarian"));
        assertNotNull(librarian);
        assertEquals("librarian", librarian.getCareer(0).getName());
        assertEquals("cartographer", librarian.getCareer(1).getName());
        // other tests of the same run may have registered professions of their own
        assertEquals(6, ForgeRegistries.VILLAGER_PROFESSIONS.getValuesCollection().stream()
                .filter(p -> ((VillagerRegistry.VillagerProfession) p).getRegistryName().getNamespace().equals("minecraft")).count());
    }

    @Test
    void potionTypesAreThere() {
        var swiftness = (PotionType) ForgeRegistries.POTION_TYPES.getValue(new ResourceLocation("swiftness"));
        assertNotNull(swiftness);
        assertEquals("swiftness", swiftness.getRegistryName().getPath());
    }
}
