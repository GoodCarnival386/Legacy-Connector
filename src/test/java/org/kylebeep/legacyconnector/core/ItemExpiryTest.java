package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

class ItemExpiryTest {
    @Test
    void aKeptItemLivesAtLeastOneTick() {
        assertEquals(1200, ItemExpiry.needed(1200, 6000, 6000, 0));
        assertEquals(1, ItemExpiry.needed(0, 6000, 6000, 0));
        assertEquals(1001, ItemExpiry.needed(0, 6000, 5000, 0));
        assertEquals(0, ItemExpiry.needed(0, 6000, 6000, 1));
    }

    @Test
    void aBigMushroomIsNoTree() {
        GameForTests.boot();
        assertTrue(Saplings.growsTree(Blocks.OAK_SAPLING.defaultBlockState()));
        assertFalse(Saplings.growsTree(Blocks.RED_MUSHROOM.defaultBlockState()));
        assertFalse(Saplings.growsTree(Blocks.CRIMSON_FUNGUS.defaultBlockState()));
    }
}
