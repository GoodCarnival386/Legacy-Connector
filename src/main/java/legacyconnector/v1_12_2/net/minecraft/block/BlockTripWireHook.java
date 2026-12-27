package legacyconnector.v1_12_2.net.minecraft.block;

import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyBool;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyDirection;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockFaceShape;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.Mirror;
import legacyconnector.v1_12_2.net.minecraft.util.Rotation;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 tripwire hook: facing bits 0-1, attached bit 2, powered bit 3. The game's own acts in its modern block. */
public class BlockTripWireHook extends Block {
    public static final PropertyDirection FACING = BlockHorizontal.FACING;
    public static final PropertyBool POWERED = PropertyBool.create("powered");
    public static final PropertyBool ATTACHED = PropertyBool.create("attached");
    protected static final AxisAlignedBB HOOK_NORTH_AABB = new AxisAlignedBB(0.3125D, 0.0D, 0.625D, 0.6875D, 0.625D, 1.0D);
    protected static final AxisAlignedBB HOOK_SOUTH_AABB = new AxisAlignedBB(0.3125D, 0.0D, 0.0D, 0.6875D, 0.625D, 0.375D);
    protected static final AxisAlignedBB HOOK_WEST_AABB = new AxisAlignedBB(0.625D, 0.0D, 0.3125D, 1.0D, 0.625D, 0.6875D);
    protected static final AxisAlignedBB HOOK_EAST_AABB = new AxisAlignedBB(0.0D, 0.0D, 0.3125D, 0.375D, 0.625D, 0.6875D);

    public BlockTripWireHook() {
        super(Material.CIRCUITS);
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH).withProperty(POWERED, false).withProperty(ATTACHED, false));
        setCreativeTab(CreativeTabs.REDSTONE);
        setTickRandomly(true);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return switch (state.getValue(FACING)) {
            case EAST -> HOOK_EAST_AABB;
            case WEST -> HOOK_WEST_AABB;
            case SOUTH -> HOOK_SOUTH_AABB;
            default -> HOOK_NORTH_AABB;
        };
    }

    /** {@code Blocks.TRIPWIRE_HOOK}. */
    static boolean isGameHook(Block block) {
        return block == legacyconnector.v1_12_2.net.minecraft.init.Blocks.TRIPWIRE_HOOK || Block.mcc$named(block, "tripwire_hook");
    }

    /** On the solid side of a wall that gives no power itself. */
    @Override
    public boolean canPlaceBlockOnSide(World worldIn, BlockPos pos, EnumFacing side) {
        if (mcc$ofTheGame()) return super.canPlaceBlockOnSide(worldIn, pos, side);
        if (!side.getAxis().isHorizontal()) return false;
        BlockPos wall = pos.offset(side.getOpposite());
        IBlockState state = worldIn.getBlockState(wall);
        return !isExceptBlockForAttachWithPiston(state.getBlock()) && state.getBlockFaceShape(worldIn, wall, side) == BlockFaceShape.SOLID && !state.canProvidePower();
    }

    @Override
    public boolean canPlaceBlockAt(World worldIn, BlockPos pos) {
        if (mcc$ofTheGame()) return super.canPlaceBlockAt(worldIn, pos);
        for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) if (canPlaceBlockOnSide(worldIn, pos, side)) return true;
        return false;
    }

    @Override
    public void onBlockPlacedBy(World worldIn, BlockPos pos, IBlockState state, legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase placer,
            legacyconnector.v1_12_2.net.minecraft.item.ItemStack stack) {
        if (mcc$ofTheGame()) super.onBlockPlacedBy(worldIn, pos, state, placer, stack);
        else calculateState(worldIn, pos, state, false, false, -1, null);
    }

    /** Falls with the wall it hangs on. */
    @Override
    public void neighborChanged(IBlockState state, World worldIn, BlockPos pos, Block blockIn, BlockPos fromPos) {
        if (mcc$ofTheGame()) {
            super.neighborChanged(state, worldIn, pos, blockIn, fromPos);
            return;
        }
        if (blockIn == this || canPlaceBlockAt(worldIn, pos) && canPlaceBlockOnSide(worldIn, pos, state.getValue(FACING))) return;
        dropBlockAsItem(worldIn, pos, state, 0);
        worldIn.setBlockToAir(pos);
    }

    /** Works out the line from the hook at the position: whether it is whole (attached) and set off (powered), for the hook, its counterpart and the wire. */
    public void calculateState(World worldIn, BlockPos pos, IBlockState hookState, boolean broken, boolean tell, int changedAt, IBlockState changed) {
        EnumFacing facing = hookState.getValue(FACING);
        boolean wasWhole = hookState.getValue(ATTACHED), wasOn = hookState.getValue(POWERED);
        boolean whole = !broken, on = false;
        int length = 0;
        IBlockState[] line = new IBlockState[42];
        for (int i = 1; i < 42; ++i) {
            IBlockState there = worldIn.getBlockState(pos.offset(facing, i));
            if (isGameHook(there.getBlock())) {
                if (there.getValue(FACING) == facing.getOpposite()) length = i;
                break;
            }
            if (!BlockTripWire.isGameWire(there.getBlock()) && i != changedAt) {
                whole = false;
                continue;
            }
            if (i == changedAt && changed != null) there = changed;
            boolean armed = !there.getValue(BlockTripWire.DISARMED);
            on |= armed && there.getValue(BlockTripWire.POWERED);
            line[i] = there;
            if (i == changedAt) {
                worldIn.scheduleUpdate(pos, this, tickRate(worldIn));
                whole &= armed;
            }
        }
        whole &= length > 1;
        on &= whole;
        IBlockState result = getDefaultState().withProperty(ATTACHED, whole).withProperty(POWERED, on);
        if (length > 0) {
            BlockPos other = pos.offset(facing, length);
            EnumFacing back = facing.getOpposite();
            worldIn.setBlockState(other, result.withProperty(FACING, back), 3);
            notifyNeighbors(worldIn, other, back);
            playSound(worldIn, other, whole, on, wasWhole, wasOn);
        }
        playSound(worldIn, pos, whole, on, wasWhole, wasOn);
        if (!broken) {
            worldIn.setBlockState(pos, result.withProperty(FACING, facing), 3);
            if (tell) notifyNeighbors(worldIn, pos, facing);
        }
        if (wasWhole != whole) {
            for (int i = 1; i < length; ++i) {
                BlockPos at = pos.offset(facing, i);
                if (line[i] != null && worldIn.getBlockState(at).getMaterial() != Material.AIR) worldIn.setBlockState(at, line[i].withProperty(ATTACHED, whole), 3);
            }
        }
    }

    @Override
    public void randomTick(World worldIn, BlockPos pos, IBlockState state, java.util.Random random) {}

    @Override
    public void updateTick(World worldIn, BlockPos pos, IBlockState state, java.util.Random rand) {
        if (mcc$ofTheGame()) super.updateTick(worldIn, pos, state, rand);
        else calculateState(worldIn, pos, state, false, true, -1, null);
    }

    private void playSound(World worldIn, BlockPos pos, boolean whole, boolean on, boolean wasWhole, boolean wasOn) {
        if (on && !wasOn) mcc$sound(worldIn, pos, legacyconnector.v1_12_2.net.minecraft.init.SoundEvents.BLOCK_TRIPWIRE_CLICK_ON, 0.6F);
        else if (!on && wasOn) mcc$sound(worldIn, pos, legacyconnector.v1_12_2.net.minecraft.init.SoundEvents.BLOCK_TRIPWIRE_CLICK_OFF, 0.5F);
        else if (whole && !wasWhole) mcc$sound(worldIn, pos, legacyconnector.v1_12_2.net.minecraft.init.SoundEvents.BLOCK_TRIPWIRE_ATTACH, 0.7F);
        else if (!whole && wasWhole) {
            mcc$sound(worldIn, pos, legacyconnector.v1_12_2.net.minecraft.init.SoundEvents.BLOCK_TRIPWIRE_DETACH, 1.2F / (worldIn.rand.nextFloat() * 0.2F + 0.9F));
        }
    }

    private static void mcc$sound(World worldIn, BlockPos pos, legacyconnector.v1_12_2.net.minecraft.util.SoundEvent sound, float pitch) {
        worldIn.playSound(null, pos, sound, legacyconnector.v1_12_2.net.minecraft.util.SoundCategory.BLOCKS, 0.4F, pitch);
    }

    /** Tells the blocks around the hook and around the one it hangs on. */
    private void notifyNeighbors(World worldIn, BlockPos pos, EnumFacing side) {
        worldIn.notifyNeighborsOfStateChange(pos, this, false);
        worldIn.notifyNeighborsOfStateChange(pos.offset(side.getOpposite()), this, false);
    }

    @Override
    public void breakBlock(World worldIn, BlockPos pos, IBlockState state) {
        if (!mcc$ofTheGame()) {
            boolean on = state.getValue(POWERED);
            if (on || state.getValue(ATTACHED)) calculateState(worldIn, pos, state, true, false, -1, null);
            if (on) notifyNeighbors(worldIn, pos, state.getValue(FACING));
        }
        super.breakBlock(worldIn, pos, state);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState blockState, IBlockAccess worldIn, BlockPos pos) {
        return NULL_AABB;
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
    public boolean canProvidePower(IBlockState state) {
        return true;
    }

    @Override
    public int getWeakPower(IBlockState blockState, IBlockAccess blockAccess, BlockPos pos, EnumFacing side) {
        return blockState.getValue(POWERED) ? 15 : 0;
    }

    @Override
    public int getStrongPower(IBlockState blockState, IBlockAccess blockAccess, BlockPos pos, EnumFacing side) {
        return !blockState.getValue(POWERED) ? 0 : blockState.getValue(FACING) == side ? 15 : 0;
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(FACING, EnumFacing.byHorizontalIndex(meta & 3)).withProperty(POWERED, (meta & 8) > 0)
                .withProperty(ATTACHED, (meta & 4) > 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        int i = state.getValue(FACING).getHorizontalIndex();
        if (state.getValue(POWERED)) i |= 8;
        if (state.getValue(ATTACHED)) i |= 4;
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
        return new BlockStateContainer(this, FACING, POWERED, ATTACHED);
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess worldIn, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    /** 1.12: faces the clicked side when that side is horizontal; unpowered and unattached. */
    @Override
    public IBlockState getStateForPlacement(legacyconnector.v1_12_2.net.minecraft.world.World world, BlockPos pos, EnumFacing facing, float hitX, float hitY,
            float hitZ, int meta, legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase placer) {
        IBlockState state = getDefaultState().withProperty(POWERED, false).withProperty(ATTACHED, false);
        return facing.getAxis().isHorizontal() ? state.withProperty(FACING, facing) : state;
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.util.BlockRenderLayer getRenderLayer() {
        return legacyconnector.v1_12_2.net.minecraft.util.BlockRenderLayer.CUTOUT_MIPPED;
    }
}
