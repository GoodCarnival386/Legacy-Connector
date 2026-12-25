package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.TagParser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.WorldQuestion;

/** Forge asked about missing entries up to 1.15.2 and only logged them from 1.16.5 on: the world says which mods are of the first kind. */
class MissingMappingsQuestionTest {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    private static CompoundTag fml(String asking) throws Exception {
        return TagParser.parseTag("{Registries:{\"minecraft:item\":{ids:[{K:\"oldmod:gone\",V:1},{K:\"newmod:gone\",V:2},{K:\"minecraft:stick\",V:3}]},"
                + "\"minecraft:sound_event\":{ids:[{K:\"oldmod:noise\",V:1}]}}" + asking + "}");
    }

    private static WorldQuestion ask(String asking, boolean newer) throws Exception {
        WorldQuestion.begin();
        MissingMappings1201.question(fml(asking), ns -> newer);
        return WorldQuestion.take();
    }

    @Test
    void onlyModsOfTheVersionsThatAskedAreAskedAbout() throws Exception {
        assertNull(ask("", false), "a world of an earlier build does not say");
        WorldQuestion q = ask(",LegacyConnectorAsking:{oldmod:\"1.14.4\"}", false);
        assertNotNull(q);
        assertFalse(q.isRefusal());
        String text = q.message(true).getString();
        assertTrue(text.contains("oldmod: gone"), text);
        assertFalse(text.contains("newmod"), text);
        assertFalse(text.contains("noise"), text);
        assertNull(ask(",LegacyConnectorAsking:{oldmod:\"1.14.4\"}", true), "its mod is one for a later version now");
    }

    /** Forge 1.13.2 to 1.15.2 noted such a name in a list nothing read: neither a question nor a closed world. */
    @Test
    void aModThatAnswersWithFailKeepsNoWorldClosed() throws Exception {
        CompoundTag world = TagParser.parseTag("{Registries:{\"minecraft:item\":{ids:[{K:\"oldmod:needed\",V:1},{K:\"oldmod:other\",V:2}]}},LegacyConnectorAsking:{oldmod:\"1.15.2\"}}");
        WorldQuestion.begin();
        MissingMappings1201.apply(world.getCompound("Registries"), event -> event.getAllMappings(net.minecraft.core.registries.Registries.ITEM).stream()
                .filter(m -> m.getKey().getPath().equals("needed")).forEach(legacyconnector.v1_20_1.net.minecraftforge.registries.MissingMappingsEvent.Mapping::fail));
        MissingMappings1201.question(world, ns -> false);
        WorldQuestion q = WorldQuestion.take();
        assertNotNull(q, "the other one has no answer");
        assertFalse(q.isRefusal());
        String text = q.message(true).getString();
        assertTrue(text.contains("oldmod: other"), text);
        assertFalse(text.contains("needed"), text);
    }
}
