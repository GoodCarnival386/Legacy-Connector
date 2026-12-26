package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The structures that stood on no ground are remembered for the same mod files only. */
class StructurePreviewsMemoryTest {
    @Test
    void rememberedForTheSameMods(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("data").resolve(StructurePreviews.NONE_FILE);
        assertEquals(Set.of(), StructurePreviews.read(file, "one"));
        StructurePreviews.write(file, "one", Set.of("mod:tower", "mod:well"));
        assertEquals(Set.of("mod:tower", "mod:well"), StructurePreviews.read(file, "one"));
        assertEquals(Set.of(), StructurePreviews.read(file, "two"), "another mod set builds them again");
        Files.write(file, new byte[0]);
        assertEquals(Set.of(), StructurePreviews.read(file, "one"));
    }

    @Test
    void anotherSettingIsAnotherMarkAnotherDateIsNot(@TempDir Path config) throws Exception {
        List<String> mods = List.of("mod.jar:1:10@5");
        Path file = Files.createDirectories(config.resolve("mod")).resolve("mod.cfg");
        Files.writeString(file, "# Monday\nI:block=1\n");
        String first = StructurePreviews.mark(mods, config);
        Files.writeString(file, "# Tuesday\r\n\r\n    I:block=1\r\n");
        assertEquals(first, StructurePreviews.mark(mods, config));
        Files.writeString(file, "# Tuesday\nI:block=2\n");
        assertNotEquals(first, StructurePreviews.mark(mods, config));
        assertNotEquals(StructurePreviews.mark(mods, config), StructurePreviews.mark(List.of(), config));
        assertEquals(StructurePreviews.mark(mods, config.resolve("none")), StructurePreviews.mark(mods, config.resolve("none")));
    }

    /** The thread holds the levels of its world: a long rest ends soon after the player left it. */
    @Test
    void theRestEndsWithTheServer() throws Exception {
        long begun = System.nanoTime();
        assertFalse(StructurePreviews.rest(() -> System.nanoTime() - begun < 200_000_000L, 600_000));
        assertTrue(System.nanoTime() - begun < 20_000_000_000L);
        assertTrue(StructurePreviews.rest(() -> true, 5));
    }

    /** A world deleted in the meantime does not come back as a folder with this list in it. */
    @Test
    void aDeletedWorldStaysDeleted(@TempDir Path dir) {
        Path world = dir.resolve("gone");
        StructurePreviews.write(world.resolve("data").resolve(StructurePreviews.NONE_FILE), "one", Set.of("mod:tower"));
        assertFalse(Files.exists(world));
    }
}
