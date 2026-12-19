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
}
