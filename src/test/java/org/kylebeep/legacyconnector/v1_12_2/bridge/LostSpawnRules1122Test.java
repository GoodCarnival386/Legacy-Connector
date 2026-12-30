package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.LostDefaults1122;

/** 1.12.2's defaults for a registered block: mobs spawn on its solid top, redstone runs through a normal cube. */
class LostSpawnRules1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    private static BlockState registered(Block legacy, String name) {
        legacy.setRegistryName(new ResourceLocation("lostspawn", name));
        BlockBridge1122.register(legacy);
        return BlockBridge1122.modern(legacy).defaultBlockState();
    }

    private static boolean spawns(BlockState state) {
        return state.isValidSpawn(EmptyBlockGetter.INSTANCE, BlockPos.ZERO, EntityType.PIG);
    }

    private static boolean conducts(BlockState state) {
        return state.isRedstoneConductor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO);
    }

    @Test
    void aGlassCubeConductsNothingAndTakesNoSpawn() {
        var glass = registered(new Block(Material.GLASS), "glass");
        assertFalse(conducts(glass));
        assertFalse(spawns(glass));
    }

    @Test
    void aRockCubeDoesBoth() {
        var rock = registered(new Block(Material.ROCK), "rock");
        assertTrue(conducts(rock));
        assertTrue(spawns(rock));
    }

    @Test
    void theBlocksOwnAnswersCount() {
        var hollow = registered(new LostDefaults1122.Hollow(), "hollow");
        assertFalse(spawns(hollow));
        var insulator = registered(new LostDefaults1122.Insulator(), "insulator");
        assertFalse(conducts(insulator));
    }
}
