package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import net.minecraft.world.level.block.state.BlockBehaviour;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_12_2.adapter.Legacy1122PlainBlock;
import testmod1122.Hedge1122;

/** {@code Block.getOffset} of 1.12.2 and the place the block is drawn at are the same. */
class Offset1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK instanceof net.minecraft.core.MappedRegistry<?> r) r.unfreeze();
    }

    public static class Shifted extends Hedge1122 {
        public Shifted() {
            super(new java.util.ArrayList<>());
        }

        @Override
        public Vec3d getOffset(IBlockState state, IBlockAccess world, BlockPos pos) {
            return new Vec3d(0.25D, -0.125D * (pos.getX() & 1), 0.0D);
        }
    }

    @Test
    void theGamesPlantsAnswerWhereTheyAreDrawn() {
        for (int x = -3; x < 4; x++) {
            var drawn = net.minecraft.world.level.block.Blocks.DANDELION.defaultBlockState()
                    .getOffset(net.minecraft.world.level.EmptyBlockGetter.INSTANCE, new net.minecraft.core.BlockPos(x, 70, 11));
            var told = Blocks.YELLOW_FLOWER.getOffset(Blocks.YELLOW_FLOWER.getDefaultState(), null, new BlockPos(x, 70, 11));
            assertEquals(drawn, new net.minecraft.world.phys.Vec3(told.x, told.y, told.z));
        }
    }

    @Test
    void aBlockWithAnOffsetOfItsOwnIsDrawnThere() throws ReflectiveOperationException {
        var legacy = new Shifted();
        legacy.setRegistryName(new ResourceLocation("offsettest", "shifted"));
        var modern = new Legacy1122PlainBlock(legacy, BlockBehaviour.Properties.of());
        legacy.mcc$modern = modern;
        var at = new net.minecraft.core.BlockPos(3, 70, 5);
        var level = BlocksLevel.of(Map.of(at, modern.defaultBlockState()));
        assertEquals(new net.minecraft.world.phys.Vec3(0.25D, -0.125D, 0.0D), BlockBridge1122.ownOffset(legacy, modern.defaultBlockState(), level, at));
    }
}
