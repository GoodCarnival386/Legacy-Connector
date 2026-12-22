package legacyconnector.v1_7_10.cpw.mods.fml.common.discovery;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** A mod's annotations are found by its container although the scan read the translated jar and the container names the installed one. */
class ASMDataTableTest {
    private static final String CONFIG = "example.Config";

    private static ASMDataTable table(File scanned) {
        ASMDataTable table = new ASMDataTable();
        table.addASMData(new ModCandidate(scanned), CONFIG, "example.Mod", "CONFIG", Map.of());
        table.addASMData(new ModCandidate(new File("other.jar")), CONFIG, "other.Mod", "CONFIG", Map.of());
        return table;
    }

    @Test
    void theTranslatedJarsAnnotationsBelongToTheInstalledJar() {
        File installed = new File("mods/example.jar"), translated = new File("cache/example-0123.jar");
        var found = table(translated).mcc$annotationsOf(installed, translated).get(CONFIG);
        assertEquals(1, found.size());
        assertEquals("example.Mod", found.iterator().next().getClassName());
    }

    @Test
    void oneFileIsNotListedTwice() {
        File jar = new File("mods/example.jar");
        assertEquals(1, table(jar).mcc$annotationsOf(jar, jar).size());
        assertEquals(1, table(jar).mcc$annotationsOf(jar, null).size());
        assertTrue(table(jar).mcc$annotationsOf(null, jar).isEmpty());
    }
}
