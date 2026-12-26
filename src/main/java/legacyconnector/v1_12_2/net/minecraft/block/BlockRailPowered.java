package legacyconnector.v1_12_2.net.minecraft.block;

import legacyconnector.v1_12_2.net.minecraft.block.properties.IProperty;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyBool;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyEnum;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2's powered and activator rails: straight shapes (bits 0-2), POWERED (bit 3) while a redstone signal reaches them. */
public class BlockRailPowered extends BlockRailBase {
    public static final PropertyEnum<EnumRailDirection> SHAPE = PropertyEnum.create("shape", EnumRailDirection.class,
            d -> d != EnumRailDirection.NORTH_EAST && d != EnumRailDirection.NORTH_WEST && d != EnumRailDirection.SOUTH_EAST
                    && d != EnumRailDirection.SOUTH_WEST);
    public static final PropertyBool POWERED = PropertyBool.create("powered");
    private final boolean isActivator;

    protected BlockRailPowered() {
        this(false);
    }

    protected BlockRailPowered(boolean isActivator) {
        super(true);
        this.isActivator = isActivator;
        setDefaultState(blockState.getBaseState().withProperty(SHAPE, EnumRailDirection.NORTH_SOUTH).withProperty(POWERED, false));
    }

    /** Forge: whether this is an activator rail. */
    public boolean isActivatorRail() {
        return isActivator;
    }

    @Override
    protected void updateState(IBlockState state, World worldIn, BlockPos pos, Block blockIn) {
        boolean was = state.getValue(POWERED);
        boolean now = worldIn.isBlockPowered(pos) || findPoweredRailSignal(worldIn, pos, state, true, 0) || findPoweredRailSignal(worldIn, pos, state, false, 0);
        if (now != was) {
            worldIn.setBlockState(pos, state.withProperty(POWERED, now), 3);
            worldIn.notifyNeighborsOfStateChange(pos.down(), this, false);
            if (state.getValue(SHAPE).isAscending()) worldIn.notifyNeighborsOfStateChange(pos.up(), this, false);
        }
    }

    @Override
    public IProperty<EnumRailDirection> getShapeProperty() {
        return SHAPE;
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(SHAPE, EnumRailDirection.byMetadata(meta & 7)).withProperty(POWERED, (meta & 8) > 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        int i = state.getValue(SHAPE).getMetadata();
        if (state.getValue(POWERED)) i |= 8;
        return i;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, SHAPE, POWERED);
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState withRotation(legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState state, legacyconnector.v1_12_2.net.minecraft.util.Rotation rot) {
        return state.withProperty(SHAPE, mcc$turned(state.getValue(SHAPE), rot));
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState withMirror(legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState state, legacyconnector.v1_12_2.net.minecraft.util.Mirror mirrorIn) {
        return state.withProperty(SHAPE, mcc$mirrored(state.getValue(SHAPE), mirrorIn));
    }

    /** Whether power reaches this rail along the track in one direction, up to 8 rails away. */
    protected boolean findPoweredRailSignal(World worldIn, BlockPos pos, IBlockState state, boolean forward, int depth) {
        if (depth >= 8) return false;
        int x = pos.getX();
        int y = pos.getY();
        int z = pos.getZ();
        boolean below = true;
        EnumRailDirection shape = state.getValue(SHAPE);
        switch (shape) {
            case NORTH_SOUTH -> z += forward ? 1 : -1;
            case EAST_WEST -> x += forward ? -1 : 1;
            case ASCENDING_EAST -> {
                x += forward ? -1 : 1;
                if (!forward) {
                    ++y;
                    below = false;
                }
                shape = EnumRailDirection.EAST_WEST;
            }
            case ASCENDING_WEST -> {
                x += forward ? -1 : 1;
                if (forward) {
                    ++y;
                    below = false;
                }
                shape = EnumRailDirection.EAST_WEST;
            }
            case ASCENDING_NORTH -> {
                z += forward ? 1 : -1;
                if (!forward) {
                    ++y;
                    below = false;
                }
                shape = EnumRailDirection.NORTH_SOUTH;
            }
            case ASCENDING_SOUTH -> {
                z += forward ? 1 : -1;
                if (forward) {
                    ++y;
                    below = false;
                }
                shape = EnumRailDirection.NORTH_SOUTH;
            }
            default -> { }
        }
        return isSameRailWithPower(worldIn, new BlockPos(x, y, z), forward, depth, shape)
                || below && isSameRailWithPower(worldIn, new BlockPos(x, y - 1, z), forward, depth, shape);
    }

    /** Whether the rail at the position is of this kind, lines up with the shape and is powered itself or further along. */
    protected boolean isSameRailWithPower(World worldIn, BlockPos pos, boolean forward, int depth, EnumRailDirection shape) {
        IBlockState state = worldIn.getBlockState(pos);
        if (!(state.getBlock() instanceof BlockRailPowered rail) || rail.isActivator != isActivator) return false;
        EnumRailDirection other = state.getValue(SHAPE);
        if (shape == EnumRailDirection.EAST_WEST && (other == EnumRailDirection.NORTH_SOUTH || other == EnumRailDirection.ASCENDING_NORTH || other == EnumRailDirection.ASCENDING_SOUTH)) return false;
        if (shape == EnumRailDirection.NORTH_SOUTH && (other == EnumRailDirection.EAST_WEST || other == EnumRailDirection.ASCENDING_EAST || other == EnumRailDirection.ASCENDING_WEST)) return false;
        if (!state.getValue(POWERED)) return false;
        return worldIn.isBlockPowered(pos) || findPoweredRailSignal(worldIn, pos, state, forward, depth + 1);
    }
}
