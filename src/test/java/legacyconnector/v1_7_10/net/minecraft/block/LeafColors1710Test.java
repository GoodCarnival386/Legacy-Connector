package legacyconnector.v1_7_10.net.minecraft.block;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;

/** Spruce and birch green belong to the game's first leaves (BlockOldLeaf), not to kinds 1 and 2 of every mod's leaves (BlockLeaves of 1.7.10). */
class LeafColors1710Test {
    private static final int BASIC = 4764952, PINE = 6396257, BIRCH = 8431445;

    /** Allocated without a constructor: only the colours are asked. */
    private static class ModLeaves extends BlockLeaves {}

    @BeforeAll
    static void boot() throws Exception {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void aModsLeavesHaveOneColour() throws Exception {
        BlockLeaves leaves = Allocated.of(ModLeaves.class);
        for (int meta = 0; meta < 16; meta++) assertEquals(BASIC, leaves.getRenderColor(meta), "kind " + meta);
    }

    @Test
    void theFirstLeavesKeepTheirKinds() throws Exception {
        BlockLeaves leaves = Allocated.of(BlockOldLeaf.class);
        assertEquals(BASIC, leaves.getRenderColor(0));
        assertEquals(PINE, leaves.getRenderColor(1));
        assertEquals(BIRCH, leaves.getRenderColor(2 | 4));
        assertEquals(BASIC, leaves.getRenderColor(3));
    }

    /** 1.7.10's {@code BlockLeaves()} gives false, and only the game's own two are told the graphics level: such a mod shows its leaves with holes then. */
    @Test
    void aModsLeavesAreNotToldTheGraphicsLevel() {
        BlockLeavesBase leaves = new ModLeaves();
        org.junit.jupiter.api.Assertions.assertFalse(leaves.field_150121_P);
        org.junit.jupiter.api.Assertions.assertFalse(leaves.isOpaqueCube());
        ((BlockLeaves) leaves).setGraphicsLevel(true);
        org.junit.jupiter.api.Assertions.assertTrue(leaves.field_150121_P);
        ((BlockLeaves) leaves).setGraphicsLevel(false);
        org.junit.jupiter.api.Assertions.assertTrue(leaves.isOpaqueCube());
    }

    @Test
    void darkOakIsNoSpruce() throws Exception {
        assertEquals(BASIC, Allocated.of(BlockNewLeaf.class).getRenderColor(1));
    }
}
