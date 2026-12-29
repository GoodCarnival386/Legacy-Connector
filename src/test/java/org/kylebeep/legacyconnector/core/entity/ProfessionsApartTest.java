package org.kylebeep.legacyconnector.core.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.world.entity.npc.VillagerProfession;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Two mods may both register a profession of the same short name; each keeps its own skin and trades. */
class ProfessionsApartTest {
    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void professionsOfTheSameNameAreDifferentKeys() {
        VillagerProfession one = LegacyProfessions.withoutWorkplace("engineer"), other = LegacyProfessions.withoutWorkplace("engineer");
        assertNotEquals(one, other);
        Map<VillagerProfession, String> skins = new HashMap<>();
        skins.put(one, "first");
        skins.put(other, "second");
        assertEquals("first", skins.get(one));
        assertEquals("second", skins.get(other));
    }
}
