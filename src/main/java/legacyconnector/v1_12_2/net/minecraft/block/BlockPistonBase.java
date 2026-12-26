package legacyconnector.v1_12_2.net.minecraft.block;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.material.EnumPushReaction;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyBool;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockFaceShape;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockPistonStructureHelper;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityPiston;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.Mirror;
import legacyconnector.v1_12_2.net.minecraft.util.Rotation;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/**
 * 1.12.2 pistons: facing bits 0-2, extended bit 3. Vanilla pistons are the modern ones; for mods' pistons built on this class a redstone
 * signal moves the blocks the {@link BlockPistonStructureHelper} finds as moving blocks ({@link TileEntityPiston}), as 1.12.2 did.
 */
public class BlockPistonBase extends BlockDirectional {
    /** Minecraft 1.9 to 1.10: the way a piston placed by {@code entity} at {@code pos} faces. */
    public static EnumFacing getFacingFromEntity(legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos, legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase entity) {
        return EnumFacing.getDirectionFromEntityLiving(pos, entity);
    }

    public static final PropertyBool EXTENDED = PropertyBool.create("extended");
    protected static final AxisAlignedBB PISTON_BASE_EAST_AABB = new AxisAlignedBB(0.0D, 0.0D, 0.0D, 0.75D, 1.0D, 1.0D);
    protected static final AxisAlignedBB PISTON_BASE_WEST_AABB = new AxisAlignedBB(0.25D, 0.0D, 0.0D, 1.0D, 1.0D, 1.0D);
    protected static final AxisAlignedBB PISTON_BASE_SOUTH_AABB = new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, 1.0D, 0.75D);
    protected static final AxisAlignedBB PISTON_BASE_NORTH_AABB = new AxisAlignedBB(0.0D, 0.0D, 0.25D, 1.0D, 1.0D, 1.0D);
    protected static final AxisAlignedBB PISTON_BASE_UP_AABB = new AxisAlignedBB(0.0D, 0.0D, 0.0D, 1.0D, 0.75D, 1.0D);
    protected static final AxisAlignedBB PISTON_BASE_DOWN_AABB = new AxisAlignedBB(0.0D, 0.25D, 0.0D, 1.0D, 1.0D, 1.0D);
    protected final boolean isSticky;

    public BlockPistonBase(boolean isSticky) {
        super(Material.PISTON);
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH).withProperty(EXTENDED, false));
        setSoundType(SoundType.STONE);
        setHardness(0.5F);
        setCreativeTab(CreativeTabs.REDSTONE);
        this.isSticky = isSticky;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        if (!state.getValue(EXTENDED)) return FULL_BLOCK_AABB;
        return switch (state.getValue(FACING)) {
            case DOWN -> PISTON_BASE_DOWN_AABB;
            case UP -> PISTON_BASE_UP_AABB;
            case NORTH -> PISTON_BASE_NORTH_AABB;
            case SOUTH -> PISTON_BASE_SOUTH_AABB;
            case WEST -> PISTON_BASE_WEST_AABB;
            default -> PISTON_BASE_EAST_AABB;
        };
    }

    @Override
    public boolean isTopSolid(IBlockState state) {
        return !state.getValue(EXTENDED) || state.getValue(FACING) == EnumFacing.DOWN;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public void onBlockPlacedBy(World worldIn, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
        if (org.kylebeep.legacyconnector.v1_12_2.bridge.VanillaSwap1122.superToVanilla(this, "onBlockPlacedBy")) return; // a mod's block running in a vanilla one: the game placed it its way
        worldIn.setBlockState(pos, state.withProperty(FACING, EnumFacing.getDirectionFromEntityLiving(pos, placer)), 2);
        if (!worldIn.isRemote) checkForMove(worldIn, pos, worldIn.getBlockState(pos));
    }

    @Override
    public void neighborChanged(IBlockState state, World worldIn, BlockPos pos, Block blockIn, BlockPos fromPos) {
        if (mcc$tellGame(worldIn, pos, blockIn, fromPos)) return;
        if (!worldIn.isRemote) checkForMove(worldIn, pos, state);
    }

    @Override
    public void onBlockAdded(World worldIn, BlockPos pos, IBlockState state) {
        if (!worldIn.isRemote && worldIn.getTileEntity(pos) == null) checkForMove(worldIn, pos, state);
    }

    @Override
    public IBlockState getStateForPlacement(World worldIn, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta,
            EntityLivingBase placer) {
        return getDefaultState().withProperty(FACING, EnumFacing.getDirectionFromEntityLiving(pos, placer)).withProperty(EXTENDED, false);
    }

    /** Asks for the move as a block event (0 extend, 1 retract), which both sides run. */
    private void checkForMove(World worldIn, BlockPos pos, IBlockState state) {
        EnumFacing facing = state.getValue(FACING);
        boolean powered = shouldBeExtended(worldIn, pos, facing);
        if (powered && !state.getValue(EXTENDED)) {
            // coremod hook site (no-op unless listed)
            if (org.kylebeep.legacyconnector.v1_12_2.bridge.CoremodSitesGame1122.legacyPushPlanner(new BlockPistonStructureHelper(worldIn, pos, facing, true), worldIn, pos, facing, true)
                    .canMove()) worldIn.addBlockEvent(pos, this, 0, facing.getIndex());
        } else if (!powered && state.getValue(EXTENDED)) {
            worldIn.addBlockEvent(pos, this, 1, facing.getIndex());
        }
    }

    /**
     * The move itself, on both sides: the blocks in front travel as moving blocks with the head (event 0), or the head goes back into the piston, which is a
     * moving block itself meanwhile, and a sticky one pulls the block in front of the head along (event 1).
     */
    @Override
    public boolean eventReceived(IBlockState state, World worldIn, BlockPos pos, int id, int param) {
        if (mcc$vanilla != null || org.kylebeep.legacyconnector.v1_12_2.bridge.VanillaSwap1122.awaitsSuper(this, "eventReceived")) {
            return super.eventReceived(state, worldIn, pos, id, param); // the game's own piston
        }
        EnumFacing facing = state.getValue(FACING);
        if (!worldIn.isRemote) {
            boolean powered = shouldBeExtended(worldIn, pos, facing);
            if (powered && id == 1) {
                worldIn.setBlockState(pos, state.withProperty(EXTENDED, true), 2);
                return false;
            }
            if (!powered && id == 0) return false;
        }
        if (id == 0) {
            if (!doMove(worldIn, pos, facing, true)) return false;
            worldIn.setBlockState(pos, state.withProperty(EXTENDED, true), 3);
            worldIn.playSound(null, pos, legacyconnector.v1_12_2.net.minecraft.init.SoundEvents.BLOCK_PISTON_EXTEND,
                    legacyconnector.v1_12_2.net.minecraft.util.SoundCategory.BLOCKS, 0.5F, worldIn.rand.nextFloat() * 0.25F + 0.6F);
        } else if (id == 1) {
            if (worldIn.getTileEntity(pos.offset(facing)) instanceof TileEntityPiston head) head.clearPistonTileEntity();
            worldIn.setBlockState(pos, moving(facing), 3);
            worldIn.setTileEntity(pos, BlockPistonMoving.createTilePiston(getStateFromMeta(param), facing, false, true));
            if (isSticky) pull(worldIn, pos, facing);
            else worldIn.setBlockToAir(pos.offset(facing));
            worldIn.playSound(null, pos, legacyconnector.v1_12_2.net.minecraft.init.SoundEvents.BLOCK_PISTON_CONTRACT,
                    legacyconnector.v1_12_2.net.minecraft.util.SoundCategory.BLOCKS, 0.5F, worldIn.rand.nextFloat() * 0.15F + 0.6F);
        }
        return true;
    }

    /** A block still on its way out ends there and is not pulled back. */
    private void pull(World worldIn, BlockPos pos, EnumFacing facing) {
        BlockPos far = pos.offset(facing, 2);
        IBlockState pulled = worldIn.getBlockState(far);
        Block block = pulled.getBlock();
        if (block == legacyconnector.v1_12_2.net.minecraft.init.Blocks.PISTON_EXTENSION && worldIn.getTileEntity(far) instanceof TileEntityPiston moving
                && moving.getFacing() == facing && moving.isExtending()) {
            moving.clearPistonTileEntity();
            return;
        }
        if (!block.isAir(pulled, worldIn, far) && canPush(pulled, worldIn, far, facing.getOpposite(), false, facing)
                && (pulled.getPushReaction() == EnumPushReaction.NORMAL || isGamePiston(block))) {
            doMove(worldIn, pos, facing, false);
        }
    }

    private IBlockState moving(EnumFacing facing) {
        return legacyconnector.v1_12_2.net.minecraft.init.Blocks.PISTON_EXTENSION.getDefaultState().withProperty(BlockPistonMoving.FACING, facing)
                .withProperty(BlockPistonMoving.TYPE, headType());
    }

    private BlockPistonExtension.EnumPistonType headType() {
        return isSticky ? BlockPistonExtension.EnumPistonType.STICKY : BlockPistonExtension.EnumPistonType.DEFAULT;
    }

    /** {@code Blocks.PISTON} or {@code Blocks.STICKY_PISTON}: 1.12.2's own checks name those two, no piston of a mod. */
    static boolean isGamePiston(Block block) {
        return block == legacyconnector.v1_12_2.net.minecraft.init.Blocks.PISTON || block == legacyconnector.v1_12_2.net.minecraft.init.Blocks.STICKY_PISTON
                || Block.mcc$named(block, "piston", "sticky_piston");
    }

    public final boolean mcc$sticky() {
        return isSticky;
    }

    /** The box of the state, extended or not. */
    @Override
    public void addCollisionBoxToList(IBlockState state, World worldIn, BlockPos pos, AxisAlignedBB entityBox, List<AxisAlignedBB> collidingBoxes,
            legacyconnector.v1_12_2.net.minecraft.entity.Entity entityIn, boolean isActualState) {
        addCollisionBoxToList(pos, entityBox, collidingBoxes, state.getBoundingBox(worldIn, pos));
    }

    /** Powered from any side but the front (or from above the piston, quasi-connectivity). */
    private boolean shouldBeExtended(World worldIn, BlockPos pos, EnumFacing facing) {
        for (EnumFacing f : EnumFacing.values()) {
            if (f != facing && worldIn.isSidePowered(pos.offset(f), f)) return true;
        }
        if (worldIn.isSidePowered(pos, EnumFacing.DOWN)) return true;
        BlockPos up = pos.up();
        for (EnumFacing f : EnumFacing.values()) {
            if (f != EnumFacing.DOWN && worldIn.isSidePowered(up.offset(f), f)) return true;
        }
        return false;
    }

    /** Whether a piston can move the block there in a direction (breaking it when allowed and it breaks on push). */
    public static boolean canPush(IBlockState blockStateIn, World worldIn, BlockPos pos, EnumFacing facing, boolean destroyBlocks, EnumFacing p_185646_5_) {
        Block block = blockStateIn.getBlock();
        if (Block.mcc$named(block, "obsidian")) return false;
        var border = worldIn.getWorldBorder();
        if (border != null && !border.contains(pos)) return false;
        if (pos.getY() < 0 || facing == EnumFacing.DOWN && pos.getY() == 0) return false;
        int top = worldIn.getHeight() - 1;
        if (pos.getY() > top || facing == EnumFacing.UP && pos.getY() == top) return false;
        if (!isGamePiston(block)) {
            if (blockStateIn.getBlockHardness(worldIn, pos) == -1.0F) return false;
            switch (blockStateIn.getPushReaction()) {
                case BLOCK:
                    return false;
                case DESTROY:
                    return destroyBlocks;
                case PUSH_ONLY:
                    return facing == p_185646_5_;
                default:
                    break;
            }
        } else if (blockStateIn.getPropertyKeys().contains(EXTENDED) && blockStateIn.getValue(EXTENDED)) {
            return false;
        }
        return !block.hasTileEntity(blockStateIn);
    }

    /** Sends the blocks in front (extending) or the one in front of the head (retracting) on their way one block along; false when they cannot move. */
    protected boolean doMove(World worldIn, BlockPos pos, EnumFacing direction, boolean extending) {
        if (!extending) worldIn.setBlockToAir(pos.offset(direction));
        // coremod hook site (no-op unless listed)
        BlockPistonStructureHelper helper = org.kylebeep.legacyconnector.v1_12_2.bridge.CoremodSitesGame1122.legacyPushPlanner(new BlockPistonStructureHelper(worldIn, pos, direction, extending), worldIn, pos, direction,
                extending);
        if (!helper.canMove()) return false;
        // coremod hook site (no-op unless listed)
        org.kylebeep.legacyconnector.v1_12_2.bridge.CoremodSitesGame1122.legacyPushPlanned(helper, worldIn, direction, extending);
        var air = legacyconnector.v1_12_2.net.minecraft.init.Blocks.AIR.getDefaultState();
        List<BlockPos> move = helper.getBlocksToMove();
        List<IBlockState> carried = new ArrayList<>();
        for (BlockPos p : move) carried.add(worldIn.getBlockState(p).getActualState(worldIn, p));
        List<BlockPos> destroy = helper.getBlocksToDestroy();
        IBlockState[] states = new IBlockState[move.size() + destroy.size()];
        int k = states.length;
        EnumFacing step = extending ? direction : direction.getOpposite();
        for (int i = destroy.size() - 1; i >= 0; --i) {
            BlockPos p = destroy.get(i);
            IBlockState s = worldIn.getBlockState(p);
            s.getBlock().dropBlockAsItemWithChance(worldIn, p, s, s.getBlock() instanceof BlockSnow ? -1.0F : 1.0F, 0);
            worldIn.setBlockState(p, air, 4);
            states[--k] = s;
        }
        for (int i = move.size() - 1; i >= 0; --i) {
            BlockPos p = move.get(i);
            IBlockState s = worldIn.getBlockState(p);
            worldIn.setBlockState(p, air, 2);
            BlockPos to = p.offset(step);
            worldIn.setBlockState(to, legacyconnector.v1_12_2.net.minecraft.init.Blocks.PISTON_EXTENSION.getDefaultState().withProperty(BlockPistonMoving.FACING, direction), 4);
            worldIn.setTileEntity(to, BlockPistonMoving.createTilePiston(carried.get(i), direction, extending, false));
            states[--k] = s;
        }
        BlockPos front = pos.offset(direction);
        if (extending) {
            IBlockState head = legacyconnector.v1_12_2.net.minecraft.init.Blocks.PISTON_HEAD.getDefaultState().withProperty(BlockPistonExtension.FACING, direction)
                    .withProperty(BlockPistonExtension.TYPE, headType());
            worldIn.setBlockState(front, moving(direction), 4);
            worldIn.setTileEntity(front, BlockPistonMoving.createTilePiston(head, direction, true, true));
        }
        for (int i = destroy.size() - 1; i >= 0; --i) worldIn.notifyNeighborsOfStateChange(destroy.get(i), states[k++].getBlock(), false);
        for (int i = move.size() - 1; i >= 0; --i) worldIn.notifyNeighborsOfStateChange(move.get(i), states[k++].getBlock(), false);
        if (extending) worldIn.notifyNeighborsOfStateChange(front, legacyconnector.v1_12_2.net.minecraft.init.Blocks.PISTON_HEAD, false);
        return true;
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(FACING, getFacing(meta)).withProperty(EXTENDED, (meta & 8) > 0);
    }

    public static EnumFacing getFacing(int meta) {
        int i = meta & 7;
        return i > 5 ? null : EnumFacing.byIndex(i);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        int i = state.getValue(FACING).getIndex();
        if (state.getValue(EXTENDED)) i |= 8;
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
        return new BlockStateContainer(this, FACING, EXTENDED);
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess worldIn, IBlockState state, BlockPos pos, EnumFacing face) {
        state = getActualState(state, worldIn, pos);
        return state.getValue(FACING) != face.getOpposite() && state.getValue(EXTENDED) ? BlockFaceShape.UNDEFINED : BlockFaceShape.SOLID;
    }

    /** 1.8: with the world (unused). */
    public static EnumFacing getFacingFromEntity(legacyconnector.v1_12_2.net.minecraft.world.World world, legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos,
            legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase entity) {
        return EnumFacing.getDirectionFromEntityLiving(pos, entity);
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean causesSuffocation(IBlockState state) {
        return !state.getValue(EXTENDED);
    }

    /** Forge: a wrench turns one that is not extended. */
    @Override
    public boolean rotateBlock(World world, BlockPos pos, EnumFacing axis) {
        return !world.getBlockState(pos).getValue(EXTENDED) && super.rotateBlock(world, pos, axis);
    }
}
