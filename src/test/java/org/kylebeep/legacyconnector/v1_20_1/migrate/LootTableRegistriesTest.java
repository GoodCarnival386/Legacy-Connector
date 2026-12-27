package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.Lifecycle;
import java.util.List;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.EnchantmentTags;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Loot tables are parsed before the tags are bound; the registries of an older NeoForge build answer for a tag all the same. */
class LootTableRegistriesTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void aTagThatIsBoundLaterIsKnown() {
        var enchantments = new MappedRegistry<>(Registries.ENCHANTMENT, Lifecycle.stable());
        RegistryAccess access = new RegistryAccess.ImmutableRegistryAccess(List.of(enchantments));
        assertTrue(access.lookupOrThrow(Registries.ENCHANTMENT).get(EnchantmentTags.IN_ENCHANTING_TABLE).isEmpty());
        var known = LootTableRegistries.tagAdding(access);
        assertEquals(EnchantmentTags.IN_ENCHANTING_TABLE, known.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(EnchantmentTags.IN_ENCHANTING_TABLE).key());
        assertTrue(known.lookup(Registries.BIOME).isEmpty());
    }
}
