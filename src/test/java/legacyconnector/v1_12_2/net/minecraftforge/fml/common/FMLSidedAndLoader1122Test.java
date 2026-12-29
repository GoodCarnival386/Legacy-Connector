package legacyconnector.v1_12_2.net.minecraftforge.fml.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.Side;
import net.neoforged.fml.loading.FMLPaths;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.GameForTests;

/** FML's version lines, sided delegate and the loader's test and lookup methods. */
class FMLSidedAndLoader1122Test {
    @TempDir
    static Path gameDir;

    @BeforeAll
    static void bootstrap() {
        GameForTests.boot();
        if (FMLPaths.GAMEDIR.get() == null) FMLPaths.loadAbsolutePaths(gameDir);
    }

    private static final class Harnessed extends DummyModContainer {
        final Object mod = new Object();

        Harnessed(String id) {
            super(metadata(id));
        }

        private static ModMetadata metadata(String id) {
            var metadata = new ModMetadata();
            metadata.modId = id;
            metadata.name = id;
            metadata.version = "1";
            return metadata;
        }

        @Override public Object getMod() {
            return mod;
        }
    }

    /** Takes a harness container out of the loader again, which the loader has no method for. */
    private static void remove(ModContainer container) throws ReflectiveOperationException {
        var field = Loader.class.getDeclaredField("MCC$CORE_CONTAINERS");
        field.setAccessible(true);
        ((List<?>) field.get(null)).remove(container);
    }

    /** Minecraft, MCP, "Powered by Forge", then the mod counts; the other list is the same without the first line. */
    @Test
    void theBrandingLinesAreForgesOwn() {
        var handler = FMLCommonHandler.instance();
        handler.computeBranding();
        var lines = handler.getBrandings(true);
        assertEquals("Minecraft 1.12.2", lines.get(0));
        assertTrue(lines.get(1).startsWith("MCP "), lines.get(1));
        assertTrue(lines.get(2).startsWith("Powered by Forge 14.23.5.2860"), lines.get(2));
        assertTrue(lines.get(lines.size() - 1).matches("\\d+ mods? loaded, \\d+ mods? active"), lines.get(lines.size() - 1));
        assertEquals(lines.subList(1, lines.size()), handler.getBrandings(false));
    }

    @Test
    void theSidedDelegateIsTheClients() {
        var handler = FMLCommonHandler.instance();
        var side = handler.getSidedDelegate();
        assertNotNull(side);
        assertSame(side, handler.getSidedDelegate());
        assertEquals(Side.CLIENT, side.getSide());
        // without a window there is nothing to pump, and the call must still come back
        handler.processWindowMessages();
    }

    @Test
    void aHarnessContainerIsListedAndActive() throws Exception {
        var container = new Harnessed("answers_harness");
        var before = LoadController.mcc$active();
        try {
            Loader.instance().setupTestHarness(container);
            assertTrue(Loader.instance().getModList().contains(container));
            assertSame(container, LoadController.mcc$active());
        } finally {
            LoadController.mcc$setActive(before);
            remove(container);
        }
    }

    @Test
    void theReversedModObjectListGoesFromInstanceToContainer() throws Exception {
        var container = new Harnessed("answers_reversed");
        var before = LoadController.mcc$active();
        try {
            Loader.instance().setupTestHarness(container);
            assertSame(container, Loader.instance().getReversedModObjectList().get(container.mod));
        } finally {
            LoadController.mcc$setActive(before);
            remove(container);
        }
    }
}
