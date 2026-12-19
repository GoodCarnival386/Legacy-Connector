package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** A mod registry's Forge 36 tag folder is read beside its 1.21.1 tag directory; a folder equal to that directory adds nothing. */
class LegacyTagFolders1165Test {
    @AfterEach
    void reset() {
        LegacyTagFolders1165.clear();
    }

    @Test
    void legacyFolderIsReadForTheRegistrysDirectory() {
        LegacyTagFolders1165.register(ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath("examplemod", "gas")), "gases");
        assertEquals("tags/gases", LegacyTagFolders1165.legacyFolder("tags/examplemod/gas"));
        assertNull(LegacyTagFolders1165.legacyFolder("tags/gases"));
        assertNull(LegacyTagFolders1165.legacyFolder("tags/item"));
    }

    @Test
    void sameFolderOrNoneAddsNothing() {
        ResourceKey<net.minecraft.core.Registry<Object>> key = ResourceKey.createRegistryKey(ResourceLocation.fromNamespaceAndPath("examplemod", "gas"));
        LegacyTagFolders1165.register(key, "examplemod/gas");
        LegacyTagFolders1165.register(key, null);
        assertNull(LegacyTagFolders1165.legacyFolder("tags/examplemod/gas"));
    }
    @Test
    void tagLoadersAnswerTheir116NameAndFolder() {
        LegacyTagFolders1165.clear();
        net.minecraft.tags.TagLoader<Object> items = new net.minecraft.tags.TagLoader<>(id -> java.util.Optional.empty(), "tags/item");
        assertEquals("tags/items", LegacyTagFolders1165.tagLoaderDirectory(items));
        assertEquals("item", LegacyTagFolders1165.tagLoaderName(items));
        net.minecraft.tags.TagLoader<Object> biomes = new net.minecraft.tags.TagLoader<>(id -> java.util.Optional.empty(), "tags/worldgen/biome");
        assertEquals("tags/worldgen/biome", LegacyTagFolders1165.tagLoaderDirectory(biomes));
        LegacyTagFolders1165.register(net.minecraft.resources.ResourceKey.createRegistryKey(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath("somemod", "gas")), "gases");
        net.minecraft.tags.TagLoader<Object> gases = new net.minecraft.tags.TagLoader<>(id -> java.util.Optional.empty(), "tags/somemod/gas");
        assertEquals("tags/gases", LegacyTagFolders1165.tagLoaderDirectory(gases));
        assertEquals("gases", LegacyTagFolders1165.tagLoaderName(gases));
        LegacyTagFolders1165.clear();
    }
}
