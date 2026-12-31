package legacyconnector.v1_12_2.net.minecraftforge.common.crafting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.TreeSet;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.GameForTests;

/** The short forms of {@code CraftingHelper.findFiles}: a folder that is not there is a failure unless said otherwise, and the first failure ends the walk. */
class FindFiles1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theShortForms(@TempDir Path jar) throws Exception {
        Path folder = Files.createDirectories(jar.resolve("assets/coils/patterns"));
        for (String name : new String[] {"a.json", "b.json", "c.json"}) Files.writeString(folder.resolve(name), "{}");
        var before = Thread.currentThread().getContextClassLoader();
        try (var loader = new java.net.URLClassLoader(new java.net.URL[] {jar.toUri().toURL()}, null)) {
            Thread.currentThread().setContextClassLoader(loader);
            var seen = new TreeSet<String>();
            assertTrue(CraftingHelper.findFiles(null, "assets/coils/patterns", null, (root, file) -> seen.add(root.relativize(file).toString())));
            assertEquals("[a.json, b.json, c.json]", seen.toString());
            assertFalse(CraftingHelper.findFiles(null, "assets/coils/none", null, (root, file) -> true));
            assertFalse(CraftingHelper.findFiles(null, "assets/coils/none", null, (root, file) -> true, false));
            assertTrue(CraftingHelper.findFiles(null, "assets/coils/none", null, (root, file) -> true, true));
            int[] walked = {0};
            assertFalse(CraftingHelper.findFiles(null, "assets/coils/patterns", null, (root, file) -> ++walked[0] > 9, true));
            assertEquals(1, walked[0]);
        } finally {
            Thread.currentThread().setContextClassLoader(before);
        }
    }
}
