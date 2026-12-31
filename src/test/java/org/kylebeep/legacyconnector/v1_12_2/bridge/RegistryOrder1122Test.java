package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistryEntry;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The registry events after blocks and items go out by name, upper case or not (read from GameData.fireRegistryEvents of Forge 1.12.2). */
class RegistryOrder1122Test {
    public static class Thing extends IForgeRegistryEntry.Impl<Thing> {}

    public static class Other extends IForgeRegistryEntry.Impl<Other> {}

    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void byName() {
        var before = Registries1122.custom(new ResourceLocation("earlymod", "things"), Thing.class);
        var after = Registries1122.custom(new ResourceLocation("zmod", "others"), Other.class);
        List<Registries1122.Reg<?>> order = new ArrayList<>(Registries1122R.afterItems());
        assertTrue(order.indexOf(before) < order.indexOf(Registries1122.BIOMES));
        assertTrue(order.indexOf(after) > order.indexOf(Registries1122.VILLAGER_PROFESSIONS));
        order.removeAll(Registries1122.customRegistries());
        assertEquals(List.of(Registries1122.BIOMES, Registries1122.DATA_SERIALIZERS, Registries1122.ENCHANTMENTS, Registries1122.ENTITIES, Registries1122.POTIONS,
                Registries1122.POTION_TYPES, Registries1122.SOUND_EVENTS, Registries1122.VILLAGER_PROFESSIONS), order);
    }
}
