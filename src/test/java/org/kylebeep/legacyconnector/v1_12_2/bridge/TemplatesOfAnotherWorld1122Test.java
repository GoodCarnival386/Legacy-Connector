package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.nio.file.Files;
import java.nio.file.Path;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.world.storage.SaveHandler;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.core.WorldStateReset;

/** 1.12 made the template manager with the save handler of a world, so a world never had the templates of the one before it. */
class TemplatesOfAnotherWorld1122Test {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static SaveHandler world(Path saves) {
        return new SaveHandler(saves.toFile(), "New World", true, null);
    }

    @Test
    void aNewWorldInTheSameFolderReadsItsOwnTemplates(@TempDir Path saves) throws Exception {
        var id = new ResourceLocation("mymod", "house");
        var house = world(saves).getStructureTemplateManager().getTemplate(null, id); // captured by a mod, never written
        house.setAuthor("the first world");
        assertSame(house, world(saves).getStructureTemplateManager().get(null, id), "one manager while the world is open");

        WorldStateReset.serverStopped();
        assertNull(world(saves).getStructureTemplateManager().get(null, id), "another world, and it has no such file");

        world(saves).getStructureTemplateManager().getTemplate(null, id).setAuthor("written");
        world(saves).getStructureTemplateManager().writeTemplate(null, id);
        assertEquals(1, Files.list(saves.resolve("New World/structures")).count());
        WorldStateReset.serverStopped();
        assertEquals("written", world(saves).getStructureTemplateManager().get(null, id).getAuthor(), "the world's own file is read again");
    }
}
