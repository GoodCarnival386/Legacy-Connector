package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Which egg belongs to a mob: one that is there already means no second one, one the mod only names gives its name and picture to the one made. */
class MissingEggs1201Test {
    @Test
    void anEggIsFoundByTheNameOfItsMob() {
        assertEquals("pixie_spawn_egg", MissingEggs1201.eggOf("pixie", List.of("imp_spawn_egg", "pixie_spawn_egg", "spawn_egg_pixie")));
        assertEquals("spellbreaker_spawn_egg", MissingEggs1201.eggOf("spell_breaker", Set.of("spellbreaker_spawn_egg", "breaker_spawn_egg")), "spelt a little differently");
        assertEquals("spawn_egg_imp", MissingEggs1201.eggOf("imp", Set.of("spawn_egg_imp", "imp_egg")));
        assertEquals("imp_egg", MissingEggs1201.eggOf("imp", Set.of("imp_egg", "demon_imp_spawn_egg")));
        assertNull(MissingEggs1201.eggOf("imp", Set.of("demon_imp_spawn_egg", "imp_horn", "imp_king_spawn_egg")), "the egg of another mob");
        assertEquals(List.of(true, true, false), List.of(MissingEggs1201.isEgg("imp_egg", true), MissingEggs1201.isEgg("imp_spawn_egg", false),
                MissingEggs1201.isEgg("crocodile_egg", false)), "an egg that hatches is no spawn egg");
    }

    @Test
    void whatTheModStillShipsIsRead(@TempDir Path assets) throws Exception {
        Files.createDirectories(assets.resolve("lang"));
        Files.createDirectories(assets.resolve("models/item"));
        Files.writeString(assets.resolve("lang/en_us.json"), "{\"item.a.imp_spawn_egg\":\"Imp Spawn Egg\",\"item.b.cow_spawn_egg\":\"x\",\"item.a.leggings\":\"Leggings\"}");
        Files.writeString(assets.resolve("models/item/imp_spawn_egg.json"), "{\"parent\":\"item/template_spawn_egg\"}");
        Files.writeString(assets.resolve("models/item/owl_spawn_egg.json"), "{\"parent\":\"item/generated\",\"textures\":{\"layer0\":\"a:item/owl\"}}");
        Files.writeString(assets.resolve("models/item/bad_spawn_egg.json"), "{");
        var read = MissingEggs1201.Leftovers.read(assets, "a");
        assertEquals(Set.of("imp_spawn_egg"), read.names());
        assertEquals(Map.of("imp_spawn_egg", true, "owl_spawn_egg", false), read.models());
        assertEquals(new MissingEggs1201.Leftovers(Set.of(), Map.of()), MissingEggs1201.Leftovers.read(assets.resolve("none"), "a"));
    }
}
