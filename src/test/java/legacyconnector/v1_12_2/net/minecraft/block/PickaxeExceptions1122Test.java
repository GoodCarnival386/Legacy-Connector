package legacyconnector.v1_12_2.net.minecraft.block;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class PickaxeExceptions1122Test {
    @Test
    void forgeLeavesRedstoneOreAndObsidianToTheirOwnRule() {
        assertFalse(Block.mcc$pickaxeCounts("pickaxe", "obsidian"));
        assertFalse(Block.mcc$pickaxeCounts("pickaxe", "redstone_ore"));
        assertFalse(Block.mcc$pickaxeCounts("pickaxe", "lit_redstone_ore"));
        assertTrue(Block.mcc$pickaxeCounts("pickaxe", "stone"));
        assertTrue(Block.mcc$pickaxeCounts("shovel", "obsidian"));
    }
}
