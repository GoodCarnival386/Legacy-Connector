package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Forge events whose listeners linked to a class nobody posts: the class each version's name leads to now. */
class EventRows1225Test {
    @Test
    void theClientGameModeEventHasItsLaterNameAndMembers() {
        String event = "net/minecraftforge/client/event/ClientPlayerChangeGameModeEvent";
        for (String v : List.of("1.16.5", "1.17.1")) {
            assertEquals("net/minecraftforge/client/event/ClientPlayerChangeGameTypeEvent", Forge1201Transformer.forgeClasses(v).get(event), v);
            assertEquals("getCurrentGameType", Forge1201Transformer.forgeMembers(v).get(event + ".getCurrentGameMode"), v);
            assertEquals("getNewGameType", Forge1201Transformer.forgeMembers(v).get(event + ".getNewGameMode"), v);
        }
    }

    @Test
    void everyNameOfTheIdMappingEventLeadsToTheOneThatIsPosted() {
        String posted = "org/kylebeep/legacyconnector/v1_18_2/migrate/IdMapping1182", entry = "net/minecraftforge/registries/IdMappingEvent$ModRemapping";
        for (String v : List.of("1.13.2", "1.14.4", "1.15.2", "1.16.5")) {
            assertEquals(posted, Forge1201Transformer.forgeClasses(v).get("net/minecraftforge/fml/event/lifecycle/FMLModIdMappingEvent"), v);
            assertEquals(entry, Forge1201Transformer.forgeClasses(v).get("net/minecraftforge/fml/event/lifecycle/FMLModIdMappingEvent$ModRemapping"), v);
        }
        assertEquals(posted, Forge1201Transformer.forgeClasses("1.17.1").get("net/minecraftforge/fmllegacy/event/lifecycle/FMLModIdMappingEvent"));
        assertEquals(posted, Forge1201Transformer.forgeClasses("1.18.2").get("net/minecraftforge/event/RegistryEvent$IdMappingEvent"));
        assertEquals(entry, Forge1201Transformer.forgeClasses("1.18.2").get("net/minecraftforge/event/RegistryEvent$IdMappingEvent$ModRemapping"));
    }
}
