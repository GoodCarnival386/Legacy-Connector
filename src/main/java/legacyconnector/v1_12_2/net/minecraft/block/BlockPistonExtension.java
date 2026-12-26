package legacyconnector.v1_12_2.net.minecraft.block;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyBool;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyEnum;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockFaceShape;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.IStringSerializable;
import legacyconnector.v1_12_2.net.minecraft.util.Mirror;
import legacyconnector.v1_12_2.net.minecraft.util.Rotation;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2's piston head: facing bits 0-2, sticky bit 3; breaking it breaks the piston behind. */
public class BlockPistonExtension extends BlockDirectional {
    public static final PropertyEnum<EnumPistonType> TYPE = PropertyEnum.create("type", EnumPistonType.class);
    public static final PropertyBool SHORT = PropertyBool.create("short");

    public BlockPistonExtension() {
        super(Material.PISTON);
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH).withProperty(TYPE, EnumPistonType.DEFAULT).withProperty(SHORT, false));
        setSoundType(SoundType.STONE);
        setHardness(0.5F);
    }

    @Override
    public boolean isTopSolid(IBlockState state) {
        return state.getValue(FACING) == EnumFacing.UP;
    }

    @Override
    public void onBlockHarvested(World worldIn, BlockPos pos, IBlockState state, EntityPlayer player) {
        if (org.kylebeep.legacyconnector.v1_12_2.bridge.VanillaSwap1122.superToVanilla(this, "onBlockHarvested")) return; // a mod's block running in a vanilla one: the game removes the rest itself
        if (player.isCreative()) {
            BlockPos base = pos.offset(state.getValue(FACING).getOpposite());
            if (BlockPistonBase.isGamePiston(worldIn.getBlockState(base).getBlock())) worldIn.setBlockToAir(base);
        }
        super.onBlockHarvested(worldIn, pos, state, player);
    }

    @Override
    public void breakBlock(World worldIn, BlockPos pos, IBlockState state) {
        super.breakBlock(worldIn, pos, state);
        EnumFacing facing = state.getValue(FACING).getOpposite();
        BlockPos base = pos.offset(facing);
        IBlockState baseState = worldIn.getBlockState(base);
        if (BlockPistonBase.isGamePiston(baseState.getBlock()) && baseState.getValue(BlockPistonBase.EXTENDED)) {
            baseState.getBlock().dropBlockAsItem(worldIn, base, baseState, 0);
            worldIn.setBlockToAir(base);
        }
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean canPlaceBlockAt(World worldIn, BlockPos pos) {
        return false;
    }

    @Override
    public boolean canPlaceBlockOnSide(World worldIn, BlockPos pos, EnumFacing side) {
        return false;
    }

    @Override
    public int quantityDropped(Random random) {
        return 0;
    }

    @Override
    public void neighborChanged(IBlockState state, World worldIn, BlockPos pos, Block blockIn, BlockPos fromPos) {
        if (mcc$tellGame(worldIn, pos, blockIn, fromPos)) return;
        BlockPos base = pos.offset(state.getValue(FACING).getOpposite());
        IBlockState baseState = worldIn.getBlockState(base);
        if (!BlockPistonBase.isGamePiston(baseState.getBlock())) worldIn.setBlockToAir(pos);
        else baseState.neighborChanged(worldIn, base, blockIn, fromPos);
    }

    public static EnumFacing getFacing(int meta) {
        int i = meta & 7;
        return i > 5 ? null : EnumFacing.byIndex(i);
    }

    @Override
    public ItemStack getItem(World worldIn, BlockPos pos, IBlockState state) {
        return new ItemStack(state.getValue(TYPE) == EnumPistonType.STICKY ? legacyconnector.v1_12_2.net.minecraft.init.Blocks.STICKY_PISTON
                : legacyconnector.v1_12_2.net.minecraft.init.Blocks.PISTON);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(FACING, getFacing(meta)).withProperty(TYPE, (meta & 8) > 0 ? EnumPistonType.STICKY : EnumPistonType.DEFAULT);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        int i = state.getValue(FACING).getIndex();
        if (state.getValue(TYPE) == EnumPistonType.STICKY) i |= 8;
        return i;
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rot) {
        return state.withProperty(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirrorIn) {
        return state.withRotation(mirrorIn.toRotation(state.getValue(FACING)));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, TYPE, SHORT);
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess worldIn, IBlockState state, BlockPos pos, EnumFacing face) {
        return face == state.getValue(FACING) ? BlockFaceShape.SOLID : BlockFaceShape.UNDEFINED;
    }

    public enum EnumPistonType implements IStringSerializable {
        DEFAULT("normal"),
        STICKY("sticky");

        private final String variantName;

        EnumPistonType(String name) {
            this.variantName = name;
        }

        @Override
        public String toString() {
            return variantName;
        }

        @Override
        public String getName() {
            return variantName;
        }
    }

    protected static final AxisAlignedBB PISTON_EXTENSION_EAST_AABB = new AxisAlignedBB(0.75D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D);
    protected static final AxisAlignedBB PISTON_EXTENSION_WEST_AABB = new AxisAlignedBB(0.0D, 0.0D, 0.0D, 0.25D, 1.0D, 1.0D);
    protected static final AxisAlignedBB PISTON_EXTENSION_SOUTH_AABB = new AxisAlignedBB(0.0D, 0.0D, 0.75D, 1.0D, 1.0D, 1.0D);
    protected static final AxisAlignedBB PISTON_EXTENSION_NORTH_AABB = new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 0.25D);
    protected static final AxisAlignedBB PISTON_EXTENSION_UP_AABB = new AxisAlignedBB(0.0D, 0.75D, 0.0D, 1.0D, 1.0D, 1.0D);
    protected static final AxisAlignedBB PISTON_EXTENSION_DOWN_AABB = new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, 0.25D, 1.0D);

    /** The plate; the arm behind it only collides. */
    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return switch (state.getValue(FACING)) {
            case UP -> PISTON_EXTENSION_UP_AABB;
            case NORTH -> PISTON_EXTENSION_NORTH_AABB;
            case SOUTH -> PISTON_EXTENSION_SOUTH_AABB;
            case WEST -> PISTON_EXTENSION_WEST_AABB;
            case EAST -> PISTON_EXTENSION_EAST_AABB;
            default -> PISTON_EXTENSION_DOWN_AABB;
        };
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World world, BlockPos pos, AxisAlignedBB entityBox, java.util.List<AxisAlignedBB> collidingBoxes,
            legacyconnector.v1_12_2.net.minecraft.entity.Entity entity, boolean isActualState) {
        addCollisionBoxToList(pos, entityBox, collidingBoxes, state.getBoundingBox(world, pos));
        addCollisionBoxToList(pos, entityBox, collidingBoxes, arm(state));
    }

    /** It reaches a quarter of a block into the piston, unless the head is still on its way. */
    private static AxisAlignedBB arm(IBlockState state) {
        double far = state.getValue(SHORT) ? 1.0D : 1.25D;
        double near = 1.0D - far;
        return switch (state.getValue(FACING)) {
            case UP -> new AxisAlignedBB(0.375D, near, 0.375D, 0.625D, 0.75D, 0.625D);
            case NORTH -> new AxisAlignedBB(0.375D, 0.375D, 0.25D, 0.625D, 0.625D, far);
            case SOUTH -> new AxisAlignedBB(0.375D, 0.375D, near, 0.625D, 0.625D, 0.75D);
            case WEST -> new AxisAlignedBB(0.25D, 0.375D, 0.375D, far, 0.625D, 0.625D);
            case EAST -> new AxisAlignedBB(near, 0.375D, 0.375D, 0.75D, 0.625D, 0.625D);
            default -> new AxisAlignedBB(0.375D, 0.25D, 0.375D, 0.625D, far, 0.625D);
        };
    }

    @Override
    public boolean shouldSideBeRendered(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
        return true;
    }
}
