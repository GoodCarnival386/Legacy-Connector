package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** Forge 36's {@code tagFolder}: NeoForge's tag directory of the registry also reads the mod's old folder. */
class TagFolders1165Test {
    @AfterEach
    void reset() {
        TagFolders1165.clear();
    }

    @Test
    void oldFolderIsReadForTheRegistrysNeoForgeDirectory() {
        TagFolders1165.register(ResourceKey.createRegistryKey(ResourceLocation.parse("mymod:gas")), "gases");
        assertEquals("tags/gases", TagFolders1165.oldDirectory("tags/mymod/gas"));
        assertNull(TagFolders1165.oldDirectory("tags/gases"), "the old folder is not aliased further");
    }

    @Test
    void slashesAreTrimmed() {
        TagFolders1165.register(ResourceKey.createRegistryKey(ResourceLocation.parse("mymod:thing")), "/things/");
        assertEquals("tags/things", TagFolders1165.oldDirectory("tags/mymod/thing"));
    }

    @Test
    void sameFolderOrAVanillaRegistrysFolderIsNotRecorded() {
        TagFolders1165.register(ResourceKey.createRegistryKey(ResourceLocation.parse("mymod:gas")), "mymod/gas");
        assertNull(TagFolders1165.oldDirectory("tags/mymod/gas"));
        TagFolders1165.register(ResourceKey.createRegistryKey(ResourceLocation.parse("mymod:block_like")), "block");
        assertNull(TagFolders1165.oldDirectory("tags/mymod/block_like"));
        TagFolders1165.register(ResourceKey.createRegistryKey(ResourceLocation.parse("mymod:none")), null);
        assertNull(TagFolders1165.oldDirectory("tags/mymod/none"));
    }

    @Test
    void vanillaDirectoriesMatchTheHost() {
        // the guard's names are the host's own tag folders
        assertEquals("tags/block", Registries.tagsDirPath(Registries.BLOCK));
        assertEquals("tags/item", Registries.tagsDirPath(Registries.ITEM));
    }
}
