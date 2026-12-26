package legacyconnector.v1_12_2.net.minecraftforge.fluids;

import static org.junit.jupiter.api.Assertions.*;

import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraftforge.common.property.IExtendedBlockState;
import net.minecraft.world.level.LevelAccessor;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** What a mod's own fluid model is told about the fluid (Forge 1.12.2's BlockFluidBase.getExtendedState). */
class FluidRenderState1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static final class Some extends World {
        final Map<BlockPos, IBlockState> placed = new HashMap<>();

        Some() {
            super((LevelAccessor) Proxy.newProxyInstance(LevelAccessor.class.getClassLoader(), new Class<?>[] {LevelAccessor.class}, (proxy, method, args) -> {
                if (method.getReturnType() == boolean.class) return false;
                if (method.getReturnType() == int.class) return 0;
                if (method.getReturnType() == long.class) return 0L;
                return null;
            }));
        }

        @Override
        public IBlockState getBlockState(BlockPos pos) {
            return placed.getOrDefault(pos, Blocks.AIR.getDefaultState());
        }
    }

    private static final BlockPos AT = new BlockPos(5, 60, 5);

    private static float[] corners(BlockFluidClassic fluid, Some world) {
        var state = (IExtendedBlockState) fluid.getExtendedState(world.getBlockState(AT), world, AT);
        var out = new float[4];
        for (int i = 0; i < 4; i++) out[i] = state.getValue(BlockFluidBase.LEVEL_CORNERS[i]);
        return out;
    }

    @Test
    void theCornersOfASourceAndOfOneUnderMoreFluid() {
        var fluid = new BlockFluidClassic(new Fluid("renderstate", null, null), Material.WATER);
        assertEquals(9, BlockFluidBase.FLUID_RENDER_PROPS.size());
        var world = new Some();
        world.placed.put(AT, fluid.getDefaultState());
        // alone: its own 8/9 counts eleven times, the three empty neighbours once each
        float alone = 8.0F / 9.0F * 11.0F / 14.0F;
        assertArrayEquals(new float[] {alone, alone, alone, alone}, corners(fluid, world), 1.0E-4F);
        var state = (IExtendedBlockState) fluid.getExtendedState(world.getBlockState(AT), world, AT);
        assertEquals(-1000.0F, state.getValue(BlockFluidBase.FLOW_DIRECTION), "still");
        // fluid above the western neighbour lifts the two western corners
        world.placed.put(AT.add(-1, 1, 0), fluid.getDefaultState());
        assertArrayEquals(new float[] {1.0F, 1.0F, alone, alone}, corners(fluid, world), 1.0E-4F);
        // fluid above the block itself: full
        world.placed.put(AT.up(), fluid.getDefaultState());
        assertArrayEquals(new float[] {1.0F, 1.0F, 1.0F, 1.0F}, corners(fluid, world), 1.0E-4F);
    }
}
