package legacyconnector.v1_12_2.net.minecraft.block;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyBool;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyDirection;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockFaceShape;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntitySkull;
import legacyconnector.v1_12_2.net.minecraft.util.EnumBlockRenderType;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.Mirror;
import legacyconnector.v1_12_2.net.minecraft.util.Rotation;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 mob heads: on the floor or a wall (facing bits 0-2), no-drop bit 3; the kind and rotation are the tile entity's. */
public class BlockSkull extends BlockContainer {
    public static final PropertyDirection FACING = BlockDirectional.FACING;
    public static final PropertyBool NODROP = PropertyBool.create("nodrop");
    protected static final AxisAlignedBB DEFAULT_AABB = new AxisAlignedBB(0.25D, 0.0D, 0.25D, 0.75D, 0.5D, 0.75D);
    protected static final AxisAlignedBB NORTH_AABB = new AxisAlignedBB(0.25D, 0.25D, 0.5D, 0.75D, 0.75D, 1.0D);
    protected static final AxisAlignedBB SOUTH_AABB = new AxisAlignedBB(0.25D, 0.25D, 0.0D, 0.75D, 0.75D, 0.5D);
    protected static final AxisAlignedBB WEST_AABB = new AxisAlignedBB(0.5D, 0.25D, 0.25D, 1.0D, 0.75D, 0.75D);
    protected static final AxisAlignedBB EAST_AABB = new AxisAlignedBB(0.0D, 0.25D, 0.25D, 0.5D, 0.75D, 0.75D);

    protected BlockSkull() {
        super(Material.CIRCUITS);
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH).withProperty(NODROP, false));
    }

    @Override
    public String getLocalizedName() {
        return legacyconnector.v1_12_2.net.minecraft.util.text.translation.I18n.translateToLocal("tile.skull.skeleton.name");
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
    public boolean hasCustomBreakingProgress(IBlockState state) {
        return true;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return switch (state.getValue(FACING)) {
            case NORTH -> NORTH_AABB;
            case SOUTH -> SOUTH_AABB;
            case WEST -> WEST_AABB;
            case EAST -> EAST_AABB;
            default -> DEFAULT_AABB;
        };
    }

    @Override
    public IBlockState getStateForPlacement(World worldIn, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta,
            EntityLivingBase placer) {
        return getDefaultState().withProperty(FACING, placer.getHorizontalFacing()).withProperty(NODROP, false);
    }

    @Override
    public TileEntity createNewTileEntity(World worldIn, int meta) {
        return new TileEntitySkull();
    }

    @Override
    public ItemStack getItem(World worldIn, BlockPos pos, IBlockState state) {
        TileEntity te = worldIn.getTileEntity(pos);
        int type = te instanceof TileEntitySkull skull ? skull.getSkullType() : 0;
        return new ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Items.SKULL, 1, type);
    }

    @Override
    public void dropBlockAsItemWithChance(World worldIn, BlockPos pos, IBlockState state, float chance, int fortune) {
    }

    @Override
    public void onBlockHarvested(World worldIn, BlockPos pos, IBlockState state, EntityPlayer player) {
        if (org.kylebeep.legacyconnector.v1_12_2.bridge.VanillaSwap1122.superToVanilla(this, "onBlockHarvested")) return; // a mod's block running in a vanilla one: the game removes the rest itself
        if (player.isCreative() && !mcc$ofTheGame()) { // the game's head has no such state (it became another head), and drops by its own loot table
            state = state.withProperty(NODROP, true);
            worldIn.setBlockState(pos, state, 4);
        }
        super.onBlockHarvested(worldIn, pos, state, player);
    }

    @Override
    public void breakBlock(World worldIn, BlockPos pos, IBlockState state) {
        if (!worldIn.isRemote && !state.getValue(NODROP)) {
            TileEntity te = worldIn.getTileEntity(pos);
            if (te instanceof TileEntitySkull) for (ItemStack drop : getDrops(worldIn, pos, state, 0)) spawnAsEntity(worldIn, pos, drop);
        }
        super.breakBlock(worldIn, pos, state);
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return legacyconnector.v1_12_2.net.minecraft.init.Items.SKULL;
    }

    private static final com.google.common.base.Predicate<legacyconnector.v1_12_2.net.minecraft.block.state.BlockWorldState> IS_WITHER_SKELETON = at -> at.getBlockState() != null
            && at.getBlockState().getBlock() == legacyconnector.v1_12_2.net.minecraft.init.Blocks.SKULL && at.getTileEntity() instanceof TileEntitySkull skull && skull.getSkullType() == 1;
    private legacyconnector.v1_12_2.net.minecraft.block.state.pattern.BlockPattern witherBasePattern;
    private legacyconnector.v1_12_2.net.minecraft.block.state.pattern.BlockPattern witherPattern;

    private static legacyconnector.v1_12_2.net.minecraft.block.state.pattern.FactoryBlockPattern mcc$body(legacyconnector.v1_12_2.net.minecraft.block.state.pattern.FactoryBlockPattern pattern) {
        return pattern.where('#', legacyconnector.v1_12_2.net.minecraft.block.state.BlockWorldState.hasState(legacyconnector.v1_12_2.net.minecraft.block.state.pattern.BlockStateMatcher.forBlock(legacyconnector.v1_12_2.net.minecraft.init.Blocks.SOUL_SAND)))
                .where('~', legacyconnector.v1_12_2.net.minecraft.block.state.BlockWorldState.hasState(legacyconnector.v1_12_2.net.minecraft.block.state.pattern.BlockMaterialMatcher.forMaterial(Material.AIR)));
    }

    /** The soul sand of a wither, with nothing where the heads go. */
    protected legacyconnector.v1_12_2.net.minecraft.block.state.pattern.BlockPattern getWitherBasePattern() {
        if (witherBasePattern == null) witherBasePattern = mcc$body(legacyconnector.v1_12_2.net.minecraft.block.state.pattern.FactoryBlockPattern.start().aisle("   ", "###", "~#~")).build();
        return witherBasePattern;
    }

    protected legacyconnector.v1_12_2.net.minecraft.block.state.pattern.BlockPattern getWitherPattern() {
        if (witherPattern == null) witherPattern = mcc$body(legacyconnector.v1_12_2.net.minecraft.block.state.pattern.FactoryBlockPattern.start().aisle("^^^", "###", "~#~")).where('^', IS_WITHER_SKELETON).build();
        return witherPattern;
    }

    /** Whether a wither skull put there would finish a wither (a dispenser puts it there then, else onto a head). */
    public boolean canDispenserPlace(World worldIn, BlockPos pos, ItemStack stack) {
        return stack.mcc$rawDamage() == 1 && pos.getY() >= 2 && worldIn.getDifficulty() != legacyconnector.v1_12_2.net.minecraft.world.EnumDifficulty.PEACEFUL
                && !worldIn.isRemote && getWitherBasePattern().match(worldIn, pos) != null;
    }

    /** The wither appears when its pattern is complete (the modern wither skull does it in game). */
    public void checkWitherSpawn(World worldIn, BlockPos pos, TileEntitySkull te) {
        var level = worldIn.mcc$liveLevel(); // no wither while a chunk generates (the real level would be waited for)
        if (level == null || worldIn.isRemote) return;
        var mp = org.kylebeep.legacyconnector.v1_12_2.bridge.Inventories1122.pos(pos);
        var be = level.getBlockEntity(mp);
        if (be instanceof net.minecraft.world.level.block.entity.SkullBlockEntity skull) {
            net.minecraft.world.level.block.WitherSkullBlock.checkSpawn(level, mp, skull);
        }
    }

    @Override
    public boolean canPlaceBlockAt(World worldIn, BlockPos pos) {
        return worldIn.getBlockState(pos).getBlock().isReplaceable(worldIn, pos);
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(FACING, EnumFacing.byIndex(meta & 7)).withProperty(NODROP, (meta & 8) > 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        int i = state.getValue(FACING).getIndex();
        if (state.getValue(NODROP)) i |= 8;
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
        return new BlockStateContainer(this, FACING, NODROP);
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess worldIn, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    /** The head of the tile entity's kind; a player's head keeps whose it is. */
    @Override
    public void getDrops(legacyconnector.v1_12_2.net.minecraft.util.NonNullList<ItemStack> drops, IBlockAccess worldIn, BlockPos pos, IBlockState state, int fortune) {
        if (state.getValue(NODROP) || !(worldIn.getTileEntity(pos) instanceof TileEntitySkull skull)) return;
        ItemStack stack = new ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Items.SKULL, 1, skull.getSkullType());
        if (skull.getSkullType() == 3 && skull.getPlayerProfile() != null) {
            stack.setTagCompound(new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound());
            var owner = new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound();
            legacyconnector.v1_12_2.net.minecraft.nbt.NBTUtil.writeGameProfile(owner, skull.getPlayerProfile());
            stack.getTagCompound().setTag("SkullOwner", owner);
        }
        drops.add(stack);
    }
}
