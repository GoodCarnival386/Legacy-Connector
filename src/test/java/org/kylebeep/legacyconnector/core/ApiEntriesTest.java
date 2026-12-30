package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** FML took the API packages' entries out of the mod list again; the index and isModLoaded kept them. */
class ApiEntriesTest {
    private static final String PRESENT = "legacyconnector.presentLegacyMods", APIS = "legacyconnector.legacyApis";
    private final String present = System.getProperty(PRESENT), apis = System.getProperty(APIS);

    @AfterEach
    void restore() {
        set(PRESENT, present);
        set(APIS, apis);
    }

    private static void set(String key, String value) {
        if (value == null) System.clearProperty(key);
        else System.setProperty(key, value);
    }

    @org.junit.jupiter.api.BeforeAll
    static void gameFolder(@org.junit.jupiter.api.io.TempDir java.nio.file.Path dir) {
        if (net.neoforged.fml.loading.FMLPaths.GAMEDIR.get() == null) net.neoforged.fml.loading.FMLPaths.loadAbsolutePaths(dir);
    }

    @Test
    void namesOfApiPackagesAreNoMods() {
        System.setProperty(APIS, "SomeModAPI|Biome@1.0,PlainAPI@");
        assertTrue(LegacyMods.isOnlyApi("SomeModAPI|Biome", "1.12.2"));
        assertTrue(LegacyMods.isOnlyApi("PlainAPI", "1.7.10"));
        assertFalse(LegacyMods.isOnlyApi("somemod", "1.12.2"));
    }

    @Test
    void theListLeavesThemOutAndTheIndexKeepsThem1122() {
        System.setProperty(PRESENT, "SomeModAPI|Biome,1.12.2:declaredmod");
        System.setProperty(APIS, "SomeModAPI|Biome@1.0");
        var loader = legacyconnector.v1_12_2.net.minecraftforge.fml.common.Loader.instance();
        assertTrue(loader.getIndexedModList().containsKey("SomeModAPI|Biome"));
        var ids = loader.getActiveModList().stream().map(c -> c.getModId()).toList();
        assertFalse(ids.contains("SomeModAPI|Biome"), ids.toString());
        assertTrue(ids.contains("declaredmod"), ids.toString());
    }

    @Test
    void theListLeavesThemOutAndTheIndexKeepsThem1710() {
        System.setProperty(PRESENT, "SomeModAPI|Biome,1.7.10:declaredmod");
        System.setProperty(APIS, "SomeModAPI|Biome@1.0");
        var loader = legacyconnector.v1_7_10.cpw.mods.fml.common.Loader.instance();
        assertTrue(loader.getIndexedModList().containsKey("SomeModAPI|Biome"));
        var ids = loader.getModList().stream().map(c -> c.getModId()).toList();
        assertFalse(ids.contains("SomeModAPI|Biome"), ids.toString());
        assertTrue(ids.contains("declaredmod"), ids.toString());
    }
}
