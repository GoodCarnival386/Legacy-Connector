package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Forge's own entries of the mod list: mods that read every other mod's file know them by their display names. */
class ForgeContainersTest {
    @Test
    void forgesOwnEntriesHaveForgesNames() {
        assertEquals("Minecraft Forge", ForgeContainers.name("Forge"));
        assertEquals("Minecraft Forge", ForgeContainers.name("forge"));
        assertEquals("Forge Mod Loader", ForgeContainers.name("FML"));
        assertEquals("Minecraft Coder Pack", ForgeContainers.name("mcp"));
        assertEquals("Minecraft", ForgeContainers.name("Minecraft"));
        assertEquals("SomeLibrary", ForgeContainers.name("SomeLibrary"));
    }

    @Test
    void minecraftAndTheCoderPackNameAFileThatIsNotThere() {
        assertNull(ForgeContainers.source("Minecraft"), "1.7.10");
        assertEquals("minecraft.jar", ForgeContainers.source("mcp").getName());
        assertEquals("minecraft.jar", ForgeContainers.source("minecraft").getName());
        assertTrue(ForgeContainers.isForge(ForgeContainers.source("Forge")));
        assertTrue(ForgeContainers.isForge(ForgeContainers.source("SomeLibrary")));
        assertFalse(ForgeContainers.isForge(null));
        assertFalse(ForgeContainers.isForge(new java.io.File("mods/other.jar")));
    }
}
