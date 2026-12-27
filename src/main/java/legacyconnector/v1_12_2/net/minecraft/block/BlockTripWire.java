package legacyconnector.v1_12_2.net.minecraft.block;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyBool;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockFaceShape;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.BlockRenderLayer;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 tripwire string: powered (bit 0), attached (bit 2), disarmed (bit 3); the sides it connects to are its actual state. The game's own acts in its modern block. */
public class BlockTripWire extends Block {
    public static final PropertyBool POWERED = PropertyBool.create("powered");
    public static final PropertyBool ATTACHED = PropertyBool.create("attached");
    public static final PropertyBool DISARMED = PropertyBool.create("disarmed");
    public static final PropertyBool NORTH = PropertyBool.create("north");
    public static final PropertyBool EAST = PropertyBool.create("east");
    public static final PropertyBool SOUTH = PropertyBool.create("south");
    public static final PropertyBool WEST = PropertyBool.create("west");
    protected static final AxisAlignedBB AABB = new AxisAlignedBB(0.0D, 0.0625D, 0.0D, 1.0D, 0.15625D, 1.0D);
    protected static final AxisAlignedBB TRIP_WRITE_ATTACHED_AABB = new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, 0.5D, 1.0D);

    public BlockTripWire() {
        super(Material.CIRCUITS);
        setDefaultState(blockState.getBaseState().withProperty(POWERED, false).withProperty(ATTACHED, false).withProperty(DISARMED, false)
                .withProperty(NORTH, false).withProperty(EAST, false).withProperty(SOUTH, false).withProperty(WEST, false));
        setTickRandomly(true);
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return !state.getValue(ATTACHED) ? TRIP_WRITE_ATTACHED_AABB : AABB;
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess worldIn, BlockPos pos) {
        return state.withProperty(NORTH, isConnectedTo(worldIn, pos, state, EnumFacing.NORTH)).withProperty(EAST, isConnectedTo(worldIn, pos, state, EnumFacing.EAST))
                .withProperty(SOUTH, isConnectedTo(worldIn, pos, state, EnumFacing.SOUTH)).withProperty(WEST, isConnectedTo(worldIn, pos, state, EnumFacing.WEST));
    }

    /** Connects to string and to hooks facing it. */
    public static boolean isConnectedTo(IBlockAccess worldIn, BlockPos pos, IBlockState state, EnumFacing direction) {
        IBlockState other = worldIn.getBlockState(pos.offset(direction));
        Block block = other.getBlock();
        if (block instanceof BlockTripWire || Block.mcc$named(block, "tripwire")) return true;
        if (Block.mcc$named(block, "tripwire_hook") && other.getPropertyKeys().contains(BlockHorizontal.FACING)) {
            return other.getValue(BlockHorizontal.FACING) == direction.getOpposite();
        }
        return false;
    }

    @Override
    public void onBlockAdded(World worldIn, BlockPos pos, IBlockState state) {
        if (mcc$ofTheGame()) {
            super.onBlockAdded(worldIn, pos, state);
            return;
        }
        worldIn.setBlockState(pos, state, 3);
        notifyHook(worldIn, pos, state);
    }

    @Override
    public void breakBlock(World worldIn, BlockPos pos, IBlockState state) {
        if (mcc$ofTheGame()) super.breakBlock(worldIn, pos, state);
        else notifyHook(worldIn, pos, state.withProperty(POWERED, true));
    }

    /** Shears cut it without setting it off. */
    @Override
    public void onBlockHarvested(World worldIn, BlockPos pos, IBlockState state, EntityPlayer player) {
        if (mcc$ofTheGame()) {
            super.onBlockHarvested(worldIn, pos, state, player);
            return;
        }
        if (worldIn.isRemote) return;
        ItemStack held = player.getHeldItemMainhand();
        if (!held.isEmpty() && held.getItem() == legacyconnector.v1_12_2.net.minecraft.init.Items.SHEARS) worldIn.setBlockState(pos, state.withProperty(DISARMED, true), 4);
    }

    /** Tells the hooks at both ends of the line. */
    private void notifyHook(World worldIn, BlockPos pos, IBlockState state) {
        for (EnumFacing side : new EnumFacing[] {EnumFacing.SOUTH, EnumFacing.WEST}) {
            for (int i = 1; i < 42; ++i) {
                BlockPos at = pos.offset(side, i);
                IBlockState there = worldIn.getBlockState(at);
                if (BlockTripWireHook.isGameHook(there.getBlock())) {
                    if (there.getValue(BlockTripWireHook.FACING) == side.getOpposite()) {
                        legacyconnector.v1_12_2.net.minecraft.init.Blocks.TRIPWIRE_HOOK.calculateState(worldIn, at, there, false, true, i, state);
                    }
                    break;
                }
                if (!isGameWire(there.getBlock())) break;
            }
        }
    }

    /** {@code Blocks.TRIPWIRE}: 1.12.2's line is made of that one, a mod's wire is only its changed part. */
    static boolean isGameWire(Block block) {
        return block == legacyconnector.v1_12_2.net.minecraft.init.Blocks.TRIPWIRE || Block.mcc$named(block, "tripwire");
    }

    @Override
    public void onEntityCollision(World worldIn, BlockPos pos, IBlockState state, Entity entityIn) {
        if (mcc$ofTheGame()) super.onEntityCollision(worldIn, pos, state, entityIn);
        else if (!worldIn.isRemote && !state.getValue(POWERED)) updateState(worldIn, pos);
    }

    @Override
    public void randomTick(World worldIn, BlockPos pos, IBlockState state, Random random) {}

    @Override
    public void updateTick(World worldIn, BlockPos pos, IBlockState state, Random rand) {
        if (mcc$ofTheGame()) super.updateTick(worldIn, pos, state, rand);
        else if (!worldIn.isRemote && worldIn.getBlockState(pos).getValue(POWERED)) updateState(worldIn, pos);
    }

    /** Pressed while something that sets off pressure plates is in it. */
    private void updateState(World worldIn, BlockPos pos) {
        IBlockState state = worldIn.getBlockState(pos);
        boolean was = state.getValue(POWERED), pressed = false;
        for (Object o : worldIn.getEntitiesWithinAABBExcludingEntity(null, state.getBoundingBox(worldIn, pos).offset(pos))) {
            if (!((Entity) o).doesEntityNotTriggerPressurePlate()) {
                pressed = true;
                break;
            }
        }
        if (pressed != was) {
            state = state.withProperty(POWERED, pressed);
            worldIn.setBlockState(pos, state, 3);
            notifyHook(worldIn, pos, state);
        }
        if (pressed) worldIn.scheduleUpdate(new BlockPos(pos), this, tickRate(worldIn));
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
    public BlockRenderLayer getRenderLayer() {
        return BlockRenderLayer.TRANSLUCENT;
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return legacyconnector.v1_12_2.net.minecraft.init.Items.STRING;
    }

    @Override
    public ItemStack getItem(World worldIn, BlockPos pos, IBlockState state) {
        return new ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Items.STRING);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(POWERED, (meta & 1) > 0).withProperty(ATTACHED, (meta & 4) > 0).withProperty(DISARMED, (meta & 8) > 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        int i = 0;
        if (state.getValue(POWERED)) i |= 1;
        if (state.getValue(ATTACHED)) i |= 4;
        if (state.getValue(DISARMED)) i |= 8;
        return i;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, POWERED, ATTACHED, DISARMED, NORTH, EAST, WEST, SOUTH);
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess worldIn, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState withRotation(legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState state, legacyconnector.v1_12_2.net.minecraft.util.Rotation rot) {
        return BlockFence.mcc$turned(state, rot, NORTH, EAST, SOUTH, WEST);
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState withMirror(legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState state, legacyconnector.v1_12_2.net.minecraft.util.Mirror mirrorIn) {
        return BlockFence.mcc$mirrored(state, mirrorIn, NORTH, EAST, SOUTH, WEST);
    }
}
