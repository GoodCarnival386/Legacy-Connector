package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A replacement's hardness, resistance and light reach the vanilla block it replaces, and only what it changed. */
class SwappedNumbersTest {
    @BeforeAll
    static void bootstrap() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void onlyWhatTheReplacementChangedIsWritten() {
        Block block = Blocks.BLUE_WOOL;
        var state = block.defaultBlockState();
        float hardness = state.destroySpeed, resistance = block.explosionResistance;
        int light = state.lightEmission;
        var vanilla = new SwappedNumbers(0.8F, 0.8F, 0);
        try {
            assertEquals("", vanilla.write(vanilla, block, s -> true));
            assertEquals("", new SwappedNumbers(0, 0, 0).write(vanilla, block, s -> true), "it never said a number");
            assertEquals(resistance, block.explosionResistance);
            assertEquals(" resistance 1200.0 light 15", new SwappedNumbers(0.8F, 1200F, 45).write(vanilla, block, s -> true));
            assertEquals(hardness, state.destroySpeed);
            assertEquals(1200F, block.getExplosionResistance());
            assertEquals(15, state.lightEmission);
            new SwappedNumbers(-1F, 0.8F, 0).write(vanilla, block, s -> true);
            assertEquals(-1F, state.destroySpeed);
            assertEquals(3600000F, block.getExplosionResistance());
        } finally {
            state.destroySpeed = hardness;
            state.lightEmission = light;
            block.explosionResistance = resistance;
            block.properties().explosionResistance = resistance;
            block.properties().destroyTime = hardness;
        }
    }
}
