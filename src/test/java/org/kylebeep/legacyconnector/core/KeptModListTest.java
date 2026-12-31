package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The mod lists of the 1.7.10 and the 1.12.2 loader are made once when the mods are loaded and kept until something they are made of changes; a mod always
 * gets a list of its own.
 */
class KeptModListTest {
    private static final String PRESENT = "legacyconnector.presentLegacyMods";

    @TempDir
    static java.nio.file.Path gameDir;

    private String presentBefore;
    private legacyconnector.v1_7_10.cpw.mods.fml.common.LoaderState before1710;
    private legacyconnector.v1_12_2.net.minecraftforge.fml.common.LoaderState before1122;

    @BeforeAll
    static void paths() {
        if (net.neoforged.fml.loading.FMLPaths.GAMEDIR.get() == null) net.neoforged.fml.loading.FMLPaths.loadAbsolutePaths(gameDir);
    }

    @BeforeEach
    void loaded() {
        presentBefore = System.getProperty(PRESENT);
        before1710 = legacyconnector.v1_7_10.cpw.mods.fml.common.Loader.instance().getLoaderState();
        before1122 = legacyconnector.v1_12_2.net.minecraftforge.fml.common.Loader.instance().getLoaderState();
        state(true);
    }

    @AfterEach
    void restore() {
        if (presentBefore == null) System.clearProperty(PRESENT);
        else System.setProperty(PRESENT, presentBefore);
        legacyconnector.v1_7_10.cpw.mods.fml.common.Loader.mcc$setState(before1710);
        legacyconnector.v1_12_2.net.minecraftforge.fml.common.Loader.mcc$setState(before1122);
    }

    private static void state(boolean available) {
        legacyconnector.v1_7_10.cpw.mods.fml.common.Loader.mcc$setState(available ? legacyconnector.v1_7_10.cpw.mods.fml.common.LoaderState.AVAILABLE
                : legacyconnector.v1_7_10.cpw.mods.fml.common.LoaderState.INITIALIZATION);
        legacyconnector.v1_12_2.net.minecraftforge.fml.common.Loader.mcc$setState(available ? legacyconnector.v1_12_2.net.minecraftforge.fml.common.LoaderState.AVAILABLE
                : legacyconnector.v1_12_2.net.minecraftforge.fml.common.LoaderState.INITIALIZATION);
    }

    private static final Class<?>[] LOADERS = {legacyconnector.v1_7_10.cpw.mods.fml.common.Loader.class, legacyconnector.v1_12_2.net.minecraftforge.fml.common.Loader.class};

    private static Map<?, ?> kept(Class<?> loader) throws Exception {
        Method m = loader.getDeclaredMethod("mcc$mods");
        m.setAccessible(true);
        return (Map<?, ?>) m.invoke(null);
    }

    private static Map<?, ?> indexed(Class<?> loader) throws Exception {
        return (Map<?, ?>) loader.getMethod("getIndexedModList").invoke(loader.getMethod("instance").invoke(null));
    }

    @Test
    void keptWhileNothingChanges() throws Exception {
        for (Class<?> loader : LOADERS) {
            assertSame(kept(loader), kept(loader), loader.getName());
            state(false);
            assertNotSame(kept(loader), kept(loader), "made anew while the mods load");
            state(true);
        }
    }

    @Test
    void aChangeOfTheLoadersListShows() throws Exception {
        for (Class<?> loader : LOADERS) {
            System.setProperty(PRESENT, "");
            assertFalse(indexed(loader).keySet().contains("LaterThing"));
            System.setProperty(PRESENT, "LaterThing");
            assertTrue(indexed(loader).keySet().contains("LaterThing"), loader.getName());
        }
    }

    @Test
    void whatAModDoesToItsListStaysWithIt() throws Exception {
        for (Class<?> loader : LOADERS) {
            Map<?, ?> own = indexed(loader);
            int size = own.size();
            assertTrue(size > 0);
            own.clear();
            assertEquals(size, indexed(loader).size(), loader.getName());
        }
        var loader = legacyconnector.v1_12_2.net.minecraftforge.fml.common.Loader.instance();
        int size = loader.getActiveModList().size();
        assertTrue(size > 0);
        loader.getActiveModList().clear();
        assertEquals(size, loader.getActiveModList().size());
    }

    /** 1.7.10's list of active mods is the loader's own, as in Forge: mods change the order of the lifecycle events in it. */
    @Test
    void aChangeOfTheActiveModsOf1710Stays() {
        var loader = legacyconnector.v1_7_10.cpw.mods.fml.common.Loader.instance();
        var live = loader.getActiveModList();
        var before = new java.util.ArrayList<>(live);
        assertTrue(before.size() > 0);
        try {
            live.clear();
            assertSame(live, loader.getActiveModList());
            assertEquals(0, loader.getActiveModList().size());
        } finally {
            live.addAll(before); // the list is one for the whole test run
        }
    }
}
