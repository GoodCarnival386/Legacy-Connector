package org.kylebeep.legacyconnector.loader.mapping;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.transform.Mcp1165Names;

/**
 * A row of a stage's tables keyed by an old member id never applies when that version's name table already gives the member a name: a mod's trees stayed
 * without their {@code doPlace} and their logs that way. Such a row needs one with the same place under the name.
 */
class RowIds1132Test {
    @Test
    void noRowIsKeyedByAnIdTheNamesReplace() throws Exception {
        List<String> dead = new ArrayList<>();
        int ids = 0;
        for (String version : new String[] {"1.13.2", "1.14.4", "1.15.2", "1.16.5"}) {
            Mcp1165Names names = Mcp1165Names.get(version);
            assertTrue(names.available(), "no " + version + " name tables in this build");
            for (String table : new String[] {"mc-calls.tsv", "mc-bridges.tsv", "mc-fields.tsv", "lib-lambdas.tsv"}) {
                Path file = Path.of(getClass().getResource("/legacyconnector/forward/1.13.2/mc-calls.tsv").toURI()).getParent().resolveSibling(version).resolve(table);
                if (!Files.exists(file)) continue;
                Set<String> keys = new HashSet<>();
                List<String[]> byId = new ArrayList<>();
                for (String line : Files.readAllLines(file)) {
                    if (line.isBlank() || line.startsWith("#")) continue;
                    String[] f = line.split("\t", -1);
                    keys.add(f[0] + " " + f[1] + " " + f[2]);
                    if (f[1].matches("(func|field)_\\d+_.*")) byId.add(f);
                }
                for (String[] f : byId) {
                    ids++;
                    String name = names.memberName(f[1]);
                    if (name != null && !name.equals(f[1]) && !keys.contains(f[0] + " " + name + " " + f[2])) dead.add(version + " " + table + ": " + f[0] + "." + f[1] + " is " + name);
                }
            }
        }
        assertEquals(List.of(), dead);
        assertTrue(ids > 400, "rows with an id read: " + ids);
    }
}
