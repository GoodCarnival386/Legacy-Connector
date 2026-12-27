package legacyconnector.v1_12_2.net.minecraft.block;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyDirection;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyEnum;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockFaceShape;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityPiston;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.Mirror;
import legacyconnector.v1_12_2.net.minecraft.util.Rotation;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2's moving piston block (the block being pushed, with its tile entity): facing bits 0-2, sticky bit 3. */
public class BlockPistonMoving extends BlockContainer {
    public static final PropertyDirection FACING = BlockPistonExtension.FACING;
    public static final PropertyEnum<BlockPistonExtension.EnumPistonType> TYPE = BlockPistonExtension.TYPE;

    public BlockPistonMoving() {
        super(Material.PISTON);
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH).withProperty(TYPE, BlockPistonExtension.EnumPistonType.DEFAULT));
        setHardness(-1.0F);
    }

    @Override
    public TileEntity createNewTileEntity(World worldIn, int meta) {
        return null;
    }

    /** The tile entity of a block in motion. */
    public static TileEntity createTilePiston(IBlockState blockStateIn, EnumFacing facingIn, boolean extendingIn, boolean shouldHeadBeRenderedIn) {
        return new TileEntityPiston(blockStateIn, facingIn, extendingIn, shouldHeadBeRenderedIn);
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
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public int quantityDropped(Random random) {
        return 1; // of nothing (getItemDropped)
    }

    @Override
    public ItemStack getItem(World worldIn, BlockPos pos, IBlockState state) {
        return ItemStack.EMPTY;
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(FACING, BlockPistonExtension.getFacing(meta))
                .withProperty(TYPE, (meta & 8) > 0 ? BlockPistonExtension.EnumPistonType.STICKY : BlockPistonExtension.EnumPistonType.DEFAULT);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        int i = state.getValue(FACING).getIndex();
        if (state.getValue(TYPE) == BlockPistonExtension.EnumPistonType.STICKY) i |= 8;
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
        return new BlockStateContainer(this, FACING, TYPE);
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess worldIn, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    private static TileEntityPiston getTilePistonAt(IBlockAccess world, BlockPos pos) {
        return world.getTileEntity(pos) instanceof TileEntityPiston piston ? piston : null;
    }

    /** The block in motion where it is now; a full block without its tile entity. */
    @Override
    public legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        TileEntityPiston piston = getTilePistonAt(source, pos);
        return piston != null ? piston.getAABB(source, pos) : FULL_BLOCK_AABB;
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) {
        TileEntityPiston piston = getTilePistonAt(world, pos);
        return piston == null ? null : piston.getAABB(world, pos);
    }

    @Override
    public void addCollisionBoxToList(IBlockState state, World worldIn, BlockPos pos, legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB entityBox,
            java.util.List<legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB> collidingBoxes, legacyconnector.v1_12_2.net.minecraft.entity.Entity entityIn,
            boolean isActualState) {
        TileEntityPiston piston = getTilePistonAt(worldIn, pos);
        if (piston != null) piston.addCollissionAABBs(worldIn, pos, entityBox, collidingBoxes, entityIn);
    }

    @Override
    public void neighborChanged(IBlockState state, World worldIn, BlockPos pos, Block blockIn, BlockPos fromPos) {
        if (!worldIn.isRemote) worldIn.getTileEntity(pos);
    }

    /** Broken while it moves, the block is put in place first. */
    @Override
    public void breakBlock(World worldIn, BlockPos pos, IBlockState state) {
        TileEntityPiston piston = getTilePistonAt(worldIn, pos);
        if (piston != null) piston.clearPistonTileEntity();
        else super.breakBlock(worldIn, pos, state);
    }

    /** The extended piston behind it goes with it. */
    @Override
    public void onPlayerDestroy(World worldIn, BlockPos pos, IBlockState state) {
        BlockPos behind = pos.offset(state.getValue(FACING).getOpposite());
        IBlockState base = worldIn.getBlockState(behind);
        if (base.getBlock() instanceof BlockPistonBase && base.getValue(BlockPistonBase.EXTENDED)) worldIn.setBlockToAir(behind);
    }

    /** One left without its tile entity goes when it is clicked. */
    @Override
    public boolean onBlockActivated(World worldIn, BlockPos pos, IBlockState state, legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer playerIn,
            legacyconnector.v1_12_2.net.minecraft.util.EnumHand hand, EnumFacing facing, float hitX, float hitY, float hitZ) {
        if (worldIn.isRemote || worldIn.getTileEntity(pos) != null) return false;
        worldIn.setBlockToAir(pos);
        return true;
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.item.Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return legacyconnector.v1_12_2.net.minecraft.init.Items.AIR;
    }

    @Override
    public void dropBlockAsItemWithChance(World worldIn, BlockPos pos, IBlockState state, float chance, int fortune) {
        super.dropBlockAsItemWithChance(worldIn, pos, state, 1.0F, fortune);
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.util.math.RayTraceResult collisionRayTrace(IBlockState state, World worldIn, BlockPos pos,
            legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d start, legacyconnector.v1_12_2.net.minecraft.util.math.Vec3d end) {
        return null;
    }

    /** It drops what the block in motion drops. */
    @Override
    public void getDrops(legacyconnector.v1_12_2.net.minecraft.util.NonNullList<ItemStack> drops, IBlockAccess world, BlockPos pos, IBlockState state, int fortune) {
        TileEntityPiston piston = getTilePistonAt(world, pos);
        if (piston == null) return;
        IBlockState moved = piston.getPistonState();
        drops.addAll(moved.getBlock().getDrops(world, pos, moved, fortune));
    }
}
