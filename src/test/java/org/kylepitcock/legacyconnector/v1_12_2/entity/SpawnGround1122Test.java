package org.kylepitcock.legacyconnector.v1_12_2.entity;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylepitcock.legacyconnector.GameForTests;
import org.kylepitcock.legacyconnector.v1_12_2.adapter.Legacy1122PlainBlock;
import testmod1122.HostHooks1122;

/** {@code Block.canEntitySpawn}: a 1.12.2 mod's ground may refuse the mob that is about to spawn on it. */
class SpawnGround1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    private static BlockState hosted(Block legacy, String name) {
        legacy.setRegistryName(new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("spawnground", name));
        var modern = new Legacy1122PlainBlock(legacy, BlockBehaviour.Properties.of());
        legacy.mcc$modern = modern;
        return modern.defaultBlockState();
    }

    @Test
    void onlyABlockThatSaysSoRefuses() {
        assertTrue(ForgeEvents1122.refusesSpawn(hosted(new HostHooks1122.SleepingBag(), "bag"), null));
        assertFalse(ForgeEvents1122.refusesSpawn(hosted(new Block(Material.ROCK), "rock"), null));
        assertFalse(ForgeEvents1122.refusesSpawn(Blocks.STONE.defaultBlockState(), null));
    }
}
