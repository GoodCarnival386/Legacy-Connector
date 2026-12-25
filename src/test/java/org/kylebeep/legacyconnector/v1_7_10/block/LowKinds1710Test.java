package org.kylebeep.legacyconnector.v1_7_10.block;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1710.LowKinds1710;

/** The box 1.7.10's constructors gave a mod's block built on a low vanilla one; without it the block was drawn and selected as a full one. */
class LowKinds1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static void box(Block block, double side, double top) {
        String kind = block.getClass().getSimpleName();
        assertEquals(side, block.getBlockBoundsMinX(), 1e-6, kind);
        assertEquals(1 - side, block.getBlockBoundsMaxZ(), 1e-6, kind);
        assertEquals(0, block.getBlockBoundsMinY(), 1e-6, kind);
        assertEquals(top, block.getBlockBoundsMaxY(), 1e-6, kind);
    }

    @Test
    void theyAreAsLowAsTheirKind() {
        box(new LowKinds1710.Grass(), 0.1, 0.8);
        box(new LowKinds1710.Bush(), 0.1, 0.8);
        box(new LowKinds1710.Wire(), 0, 0.0625);
        box(new LowKinds1710.Table(), 0, 0.75);
        assertEquals(0, new LowKinds1710.Table().getLightOpacity(), "light passes the enchanting table");
    }
}
