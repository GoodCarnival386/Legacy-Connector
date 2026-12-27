package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.cpw.mods.fml.client.registry.RenderingRegistry;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.entity.RenderBiped;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Armour that names its texture files by a prefix given to FML: the index leads to it, and so does the public array mods read. */
class ArmourPrefix1710Test {
    @BeforeAll
    static void game() {
        GameForTests.boot();
    }

    @Test
    void aModsPrefixStandsInTheArrayAtItsIndex() {
        int copper = RenderingRegistry.addNewArmourRendererPrefix("copper"), tin = RenderingRegistry.addNewArmourRendererPrefix("tin");
        assertEquals(copper + 1, tin);
        assertEquals("copper", RenderBiped.bipedArmorFilenamePrefix[copper]);
        assertEquals("tin", RenderBiped.bipedArmorFilenamePrefix[tin]);
        assertEquals("diamond", RenderBiped.bipedArmorFilenamePrefix[3]);
        assertEquals("tin", RenderingRegistry.mcc$armourPrefix(tin));
    }
}
