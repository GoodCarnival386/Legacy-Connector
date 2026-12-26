package org.kylebeep.legacyconnector.v1_7_10.block;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.BareKinds1710;

/** The tools Forge 1.7.10 gave the game's blocks are there while mods load: no tag is bound in this test, as then. */
class VanillaTools1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static void mined(Block block, String tool, int level) {
        assertEquals(tool, block.getHarvestTool(0));
        assertEquals(tool, block.getHarvestTool(15), "every metadata");
        assertEquals(level, block.getHarvestLevel(0));
    }

    @Test
    void theGamesBlocksNameTheirTool() {
        mined(Blocks.stone, "pickaxe", 0);
        mined(Blocks.iron_ore, "pickaxe", 1);
        mined(Blocks.emerald_ore, "pickaxe", 2);
        mined(Blocks.obsidian, "pickaxe", 3);
        mined(Blocks.dirt, "shovel", 0);
        mined(Blocks.planks, "axe", 0);
    }

    @Test
    void thePickaxesOwnThree() {
        assertTrue(Blocks.stone.isToolEffective("pickaxe", 0));
        assertFalse(Blocks.obsidian.isToolEffective("pickaxe", 0));
        assertFalse(Blocks.redstone_ore.isToolEffective("pickaxe", 0));
        assertTrue(Blocks.diamond_ore.isToolEffective("pickaxe", 0));
    }

    @Test
    void theGamesToolsNameTheirClass() {
        var pickaxe = legacyconnector.v1_7_10.net.minecraft.init.Items.iron_pickaxe;
        assertEquals(java.util.Set.of("pickaxe"), pickaxe.getToolClasses(null));
        assertEquals(2, pickaxe.getHarvestLevel(null, "pickaxe"));
        assertEquals(-1, pickaxe.getHarvestLevel(null, "axe"));
    }

    @Test
    void aModsToolKeepsItsClassAndTheLevelTheModSet() {
        var pickaxe = new testmod1710.OwnTools1710.Pickaxe();
        assertEquals(2, pickaxe.getHarvestLevel(null, "pickaxe"), "its material's");
        pickaxe.setHarvestLevel("pickaxe", 5);
        pickaxe.setHarvestLevel("axe", 1);
        assertEquals(5, pickaxe.getHarvestLevel(null, "pickaxe"));
        assertEquals(1, pickaxe.getHarvestLevel(null, "axe"));
        assertEquals(java.util.Set.of("pickaxe"), pickaxe.getToolClasses(null));
        var hammer = new testmod1710.OwnTools1710.Hammer();
        hammer.setHarvestLevel("pickaxe", 1);
        hammer.setHarvestLevel("shovel", 3);
        assertEquals(java.util.Set.of("pickaxe", "shovel"), hammer.getToolClasses(null));
        assertEquals(1, hammer.getHarvestLevel(null, "pickaxe"), "not its material's");
        assertTrue(hammer.getStrVsBlock(null, Blocks.dirt) > 1.0F);
        assertTrue(hammer.getStrVsBlock(null, Blocks.stone) > 1.0F, "each of its classes");
    }

    @Test
    void aModsBlockNamesNone() {
        assertNull(new BareKinds1710.Ore().getHarvestTool(0));
        assertEquals(-1, new BareKinds1710.Ore().getHarvestLevel(0));
    }
}
