package org.kylebeep.legacyconnector.compat.kubejs.old;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class OldFilesTest {
    @Test
    void theFoldersOfOlderVersionsAreOld() {
        for (String p : new String[] {"recipes/a.json", "loot_tables/blocks/a.json", "tags/items/a.json", "tags/blocks/mineable/pickaxe.json", "advancements/a.json"}) {
            assertTrue(OldFiles.isOld("kubejs", p), p);
        }
        assertTrue(OldFiles.isOld("forge", "loot_modifiers/global_loot_modifiers.json"));
    }

    @Test
    void todaysFoldersAreNot() {
        for (String p : new String[] {"recipe/a.json", "loot_table/blocks/a.json", "tags/item/a.json", "worldgen/placed_feature/a.json", "loot_modifiers/a.json"}) {
            assertFalse(OldFiles.isOld("kubejs", p), p);
        }
    }

    @Test
    void scriptFoldersOfAllVersions() {
        assertTrue(OldScripts.isScript("server_scripts/a/b.js"));
        assertTrue(OldScripts.isScript("startup/a.js"));
        assertTrue(OldScripts.isScript("data/pack/kubejs/a.js"));
        assertFalse(OldScripts.isScript("assets/kubejs/a.js"));
    }
}
