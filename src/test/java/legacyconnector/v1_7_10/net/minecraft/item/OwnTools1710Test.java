package legacyconnector.v1_7_10.net.minecraft.item;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.Tools1710;

/** What a mod's pickaxe, axe and shovel inherit from 1.7.10's: the speed goes by material, and which blocks they may take. */
class OwnTools1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @Test
    void theSpeedGoesByMaterial() {
        var stone = Item.ToolMaterial.STONE;
        float fast = stone.getEfficiencyOnProperMaterial();
        var pickaxe = new Tools1710.Pickaxe(stone);
        assertEquals(fast, pickaxe.getStrVsBlock(null, new Tools1710.Lump(Material.iron)));
        assertEquals(fast, pickaxe.getStrVsBlock(null, new Tools1710.Lump(Material.rock)));
        assertEquals(1.0F, pickaxe.getStrVsBlock(null, new Tools1710.Lump(Material.wood)));
        var axe = new Tools1710.Axe(stone);
        assertEquals(fast, axe.getStrVsBlock(null, new Tools1710.Lump(Material.wood)));
        assertEquals(fast, axe.getStrVsBlock(null, new Tools1710.Lump(Material.vine)));
        assertEquals(1.0F, axe.getStrVsBlock(null, new Tools1710.Lump(Material.rock)));
    }

    @Test
    void aPickaxeTakesWhatItsLevelAllows() {
        var stone = new Tools1710.Pickaxe(Item.ToolMaterial.STONE);
        var iron = new Tools1710.Pickaxe(Item.ToolMaterial.IRON);
        var diamond = new Tools1710.Pickaxe(Item.ToolMaterial.EMERALD);
        assertTrue(stone.canItemHarvestBlock(Blocks.iron_ore));
        assertFalse(stone.canItemHarvestBlock(Blocks.redstone_ore));
        assertTrue(iron.canItemHarvestBlock(Blocks.redstone_ore));
        assertFalse(iron.canItemHarvestBlock(Blocks.obsidian));
        assertTrue(diamond.canItemHarvestBlock(Blocks.obsidian));
        assertTrue(stone.canItemHarvestBlock(new Tools1710.Lump(Material.anvil)));
        assertFalse(stone.canItemHarvestBlock(new Tools1710.Lump(Material.wood)));
    }

    @Test
    void aLevelTheModSetCountsBeforeTheMaterials() {
        var pickaxe = new Tools1710.Pickaxe(Item.ToolMaterial.WOOD);
        assertEquals(0, pickaxe.getHarvestLevel(null, "pickaxe"));
        pickaxe.setHarvestLevel("pickaxe", 10);
        assertEquals(10, pickaxe.getHarvestLevel(null, "pickaxe"));
        // another class beside it: the tool stays a pickaxe
        pickaxe.setHarvestLevel("shovel", 2);
        assertEquals(java.util.Set.of("pickaxe"), pickaxe.getToolClasses(null));
        assertEquals(2, pickaxe.getHarvestLevel(null, "shovel"));
    }

    /** Forge 1.4.7 to 1.6.4 kept the classes in a map by item: null was a key like any other, and a second put replaced the first. */
    @Test
    void theOldToolClassIsTheOneSetLast() {
        legacyconnector.v1_6_4.forward.Forward164.setToolClass(null, "axe", 10);
        var drill = new Item();
        legacyconnector.v1_6_4.forward.Forward164.setToolClass(drill, "shovel", 10);
        legacyconnector.v1_6_4.forward.Forward164.setToolClass(drill, "pickaxe", 10);
        assertEquals(java.util.Set.of("pickaxe"), drill.getToolClasses(null));
        assertEquals(-1, drill.getHarvestLevel(null, "shovel"));
    }

    @Test
    void silkTouchGivesTheUprightLog() {
        var log = Blocks.log.mcc$createStackedBlock(4 | 2);
        assertEquals(2, log.getItemDamage());
    }

    @Test
    void aShovelTakesSnow() {
        var spade = new Tools1710.Spade(Item.ToolMaterial.STONE);
        assertTrue(spade.canItemHarvestBlock(Blocks.snow));
        assertFalse(spade.canItemHarvestBlock(Blocks.dirt));
    }

    /** Also for a pickaxe: it is what the class set last says, and no pickaxe any more. */
    @Test
    void theOldToolClassReplacesTheKindOfTool() {
        var pickaxe = new Tools1710.Pickaxe(Item.ToolMaterial.STONE);
        legacyconnector.v1_6_4.forward.Forward164.setToolClass(pickaxe, "shovel", 2);
        assertEquals(java.util.Set.of("shovel"), pickaxe.getToolClasses(null));
        assertEquals(2, pickaxe.getHarvestLevel(null, "shovel"));
        assertEquals(-1, pickaxe.getHarvestLevel(null, "pickaxe"));
    }

    /** ForgeHooks.canHarvestBlock asks for the block's class, not for the classes the tool names. */
    @Test
    void aClassSetBesideTheToolsOwnHarvests() {
        var pickaxe = new Tools1710.Pickaxe(Item.ToolMaterial.STONE);
        var block = new Tools1710.Lump(Material.wood);
        block.setHarvestLevel("axe", 2);
        assertFalse(pickaxe.canHarvestBlock(block, null));
        pickaxe.setHarvestLevel("axe", 1);
        assertFalse(pickaxe.canHarvestBlock(block, null));
        pickaxe.setHarvestLevel("axe", 2);
        assertTrue(pickaxe.canHarvestBlock(block, null));
    }
}
