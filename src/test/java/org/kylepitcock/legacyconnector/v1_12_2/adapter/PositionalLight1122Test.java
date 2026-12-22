package org.kylepitcock.legacyconnector.v1_12_2.adapter;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Which 1.8.9-1.12.2 blocks work out their light themselves, and that each form of the question reaches the mod's method. */
class PositionalLight1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static class Plain extends Block {
        Plain() { super(Material.ROCK); }
    }

    /** 1.9.4-1.12.2 */
    private static class ByPosition extends Block {
        ByPosition() { super(Material.ROCK); }
        @Override public int getLightValue(IBlockState state, IBlockAccess world, BlockPos pos) { return 15; }
    }

    private static class ByState extends Block {
        ByState() { super(Material.ROCK); }
        @Override public int getLightValue(IBlockState state) { return 12; }
    }

    /** 1.8.9 */
    private static class ByPosition18 extends Block {
        ByPosition18() { super(Material.ROCK); }
        @Override public int getLightValue(IBlockAccess world, BlockPos pos) { return 9; }
    }

    private static class NoState18 extends Block {
        NoState18() { super(Material.ROCK); }
        @Override public int getLightValue() { return 7; }
    }

    @Test
    void onlyABlockThatOverridesOneOfTheFormsWorksOutItsLight() {
        assertFalse(Legacy1122BlockCore.positionalLight(new Plain()));
        assertTrue(Legacy1122BlockCore.positionalLight(new ByPosition()));
        assertTrue(Legacy1122BlockCore.positionalLight(new ByState()));
        assertTrue(Legacy1122BlockCore.positionalLight(new ByPosition18()));
        assertTrue(Legacy1122BlockCore.positionalLight(new NoState18()));
    }

    @Test
    void theQuestionWithStateAndPositionReachesTheModsMethod() {
        BlockPos pos = new BlockPos(0, 0, 0);
        assertEquals(15, ask(new ByPosition(), pos));
        assertEquals(12, ask(new ByState(), pos));
        assertEquals(9, ask(new ByPosition18(), pos));
        assertEquals(7, ask(new NoState18(), pos));
        assertEquals(0, ask(new Plain(), pos));
    }

    private static int ask(Block block, BlockPos pos) {
        // none of these reads the world
        return block.getLightValue(block.getDefaultState(), null, pos);
    }
}
