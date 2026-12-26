package legacyconnector.v1_12_2.net.minecraft.block;

import legacyconnector.v1_12_2.net.minecraft.block.properties.IProperty;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyEnum;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2's plain rail: any of the ten shapes (the metadata). */
public class BlockRail extends BlockRailBase {
    public static final PropertyEnum<EnumRailDirection> SHAPE = PropertyEnum.create("shape", EnumRailDirection.class);

    protected BlockRail() {
        super(false);
        setDefaultState(blockState.getBaseState().withProperty(SHAPE, EnumRailDirection.NORTH_SOUTH));
    }

    @Override
    public IProperty<EnumRailDirection> getShapeProperty() {
        return SHAPE;
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(SHAPE, EnumRailDirection.byMetadata(meta));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(SHAPE).getMetadata();
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, SHAPE);
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState withRotation(legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState state, legacyconnector.v1_12_2.net.minecraft.util.Rotation rot) {
        return state.withProperty(SHAPE, mcc$turned(state.getValue(SHAPE), rot));
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState withMirror(legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState state, legacyconnector.v1_12_2.net.minecraft.util.Mirror mirrorIn) {
        return state.withProperty(SHAPE, mcc$mirrored(state.getValue(SHAPE), mirrorIn));
    }

    /** Power beside a rail with three neighbours switches it. */
    @Override
    protected void updateState(IBlockState state, legacyconnector.v1_12_2.net.minecraft.world.World worldIn, legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos, Block blockIn) {
        if (blockIn != null && blockIn.getDefaultState().canProvidePower() && new Rail(worldIn, pos, state).countAdjacentRails() == 3) {
            updateDir(worldIn, pos, state, false);
        }
    }
}
