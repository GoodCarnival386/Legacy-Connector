package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** A hook list an earlier mod set left in the cache is not read by a launch without a coremod of its version. */
class LiveCoremodListsTest {
    private static LegacyJar jar(LegacyVersion version, String coreModClass) {
        LegacyJar jar = new LegacyJar(Path.of(version.id() + ".jar"));
        jar.version = version;
        jar.coreModClass = coreModClass;
        return jar;
    }

    @Test
    void onlyVersionsWithACoremod() {
        Map<String, Path> lists = new LinkedHashMap<>();
        lists.put("1.7.10", Path.of("coremod-hooks-1.7.10.txt"));
        lists.put("1.12.2", Path.of("coremod-hooks-1.12.2.txt"));
        assertEquals(List.of(Path.of("coremod-hooks-1.12.2.txt")),
                LegacyModLocator.liveCoremodLists(lists, List.of(jar(LegacyVersion.V1_12_2, "a.Plugin"), jar(LegacyVersion.V1_7_10, null))));
        assertEquals(List.of(), LegacyModLocator.liveCoremodLists(lists, List.of(jar(LegacyVersion.V1_12_2, ""))));
        assertEquals(List.copyOf(lists.values()),
                LegacyModLocator.liveCoremodLists(lists, List.of(jar(LegacyVersion.V1_7_10, "b.Plugin"), jar(LegacyVersion.V1_12_2, "a.Plugin"))));
    }
}
