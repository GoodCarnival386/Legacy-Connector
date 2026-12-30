package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.BlockFluidClassic;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.Fluid;
import legacyconnector.v1_12_2.net.minecraftforge.fluids.FluidRegistry;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Two mods with a fluid of one name: the registered one names no block, the other mod's block holds it by name. */
class FluidOfAnotherMod1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    @Test
    void theBlockThatAsksForTheFluidByNameHoldsIt() {
        var texture = new ResourceLocation("lctest", "fluid");
        var first = new Fluid("lctest_twice", texture, texture);
        var second = new Fluid("lctest_twice", texture, texture);
        var other = new Fluid("lctest_other", texture, texture);
        FluidRegistry.registerFluid(first);
        FluidRegistry.registerFluid(second);
        FluidRegistry.registerFluid(other);
        Block block = new BlockFluidClassic(second, Material.WATER);
        assertNull(first.getBlock(), "the registered fluid knows of no block, as in 1.12");
        assertSame(block, FluidBridge1122.holding(first, List.of(new Block(Material.ROCK), block)));
        assertNull(FluidBridge1122.holding(other, List.of(block)));
    }
}
