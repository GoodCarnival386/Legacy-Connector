package legacyconnector.v1_12_2.net.minecraft.block;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.material.MapColor;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyBool;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockFaceShape;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;

/** 1.12.2 chorus plant: its connections to plants, flowers and end stone in six directions are its actual state. */
public class BlockChorusPlant extends Block {
    public static final PropertyBool NORTH = PropertyBool.create("north");
    public static final PropertyBool EAST = PropertyBool.create("east");
    public static final PropertyBool SOUTH = PropertyBool.create("south");
    public static final PropertyBool WEST = PropertyBool.create("west");
    public static final PropertyBool UP = PropertyBool.create("up");
    public static final PropertyBool DOWN = PropertyBool.create("down");

    protected BlockChorusPlant() {
        super(Material.PLANTS, MapColor.PURPLE);
        setCreativeTab(CreativeTabs.DECORATIONS);
        setDefaultState(blockState.getBaseState().withProperty(NORTH, false).withProperty(EAST, false).withProperty(SOUTH, false).withProperty(WEST, false)
                .withProperty(UP, false).withProperty(DOWN, false));
    }

    private static boolean connects(IBlockAccess worldIn, BlockPos pos, Block self, boolean down) {
        Block b = worldIn.getBlockState(pos).getBlock();
        return b == self || b instanceof BlockChorusFlower || Block.mcc$named(b, "chorus_plant", "chorus_flower") || down && Block.mcc$named(b, "end_stone");
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess worldIn, BlockPos pos) {
        return state.withProperty(DOWN, connects(worldIn, pos.down(), this, true)).withProperty(UP, connects(worldIn, pos.up(), this, false))
                .withProperty(NORTH, connects(worldIn, pos.north(), this, false)).withProperty(EAST, connects(worldIn, pos.east(), this, false))
                .withProperty(SOUTH, connects(worldIn, pos.south(), this, false)).withProperty(WEST, connects(worldIn, pos.west(), this, false));
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return legacyconnector.v1_12_2.net.minecraft.init.Items.CHORUS_FRUIT;
    }

    @Override
    public int quantityDropped(Random random) {
        return random.nextInt(2);
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return 0;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, NORTH, EAST, SOUTH, WEST, UP, DOWN);
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess worldIn, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.util.BlockRenderLayer getRenderLayer() {
        return legacyconnector.v1_12_2.net.minecraft.util.BlockRenderLayer.CUTOUT;
    }

    private static boolean mcc$endStone(Block block) {
        return Block.mcc$named(block, "end_stone");
    }

    /** Without room above and below no plant beside it holds this one; else a neighbour that stands on something, or what is below. */
    public boolean canSurviveAt(legacyconnector.v1_12_2.net.minecraft.world.World worldIn, BlockPos pos) {
        boolean above = worldIn.isAirBlock(pos.up());
        boolean below = worldIn.isAirBlock(pos.down());
        for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) {
            BlockPos beside = pos.offset(side);
            if (worldIn.getBlockState(beside).getBlock() != this) continue;
            if (!above && !below) return false;
            Block under = worldIn.getBlockState(beside.down()).getBlock();
            if (under == this || mcc$endStone(under)) return true;
        }
        Block under = worldIn.getBlockState(pos.down()).getBlock();
        return under == this || mcc$endStone(under);
    }

    @Override
    public boolean canPlaceBlockAt(legacyconnector.v1_12_2.net.minecraft.world.World worldIn, BlockPos pos) {
        return super.canPlaceBlockAt(worldIn, pos) && canSurviveAt(worldIn, pos);
    }

    @Override
    public void neighborChanged(IBlockState state, legacyconnector.v1_12_2.net.minecraft.world.World worldIn, BlockPos pos, Block blockIn, BlockPos fromPos) {
        if (mcc$tellGame(worldIn, pos, blockIn, fromPos)) return;
        if (org.kylebeep.legacyconnector.v1_12_2.bridge.VanillaSwap1122.superToVanilla(this)) return; // a swapped vanilla block's super call
        if (!canSurviveAt(worldIn, pos)) worldIn.scheduleUpdate(pos, this, 1);
    }

    @Override
    public void updateTick(legacyconnector.v1_12_2.net.minecraft.world.World worldIn, BlockPos pos, IBlockState state, Random rand) {
        if (mcc$ofTheGame()) super.updateTick(worldIn, pos, state, rand);
        else if (!canSurviveAt(worldIn, pos)) worldIn.destroyBlock(pos, true);
    }

    @Override
    public boolean isPassable(IBlockAccess worldIn, BlockPos pos) {
        return false;
    }

    @Override
    public boolean shouldSideBeRendered(IBlockState state, IBlockAccess worldIn, BlockPos pos, EnumFacing side) {
        if (mcc$ofTheGame()) return super.shouldSideBeRendered(state, worldIn, pos, side);
        Block beside = worldIn.getBlockState(pos.offset(side)).getBlock();
        return beside != this && !Block.mcc$named(beside, "chorus_flower") && (side != EnumFacing.DOWN || !mcc$endStone(beside));
    }

    private static final float MCC$LOW = 0.1875F;
    private static final float MCC$HIGH = 0.8125F;

    @Override
    public legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        if (mcc$ofTheGame()) return super.getBoundingBox(state, source, pos);
        state = state.getActualState(source, pos);
        return new legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB(state.getValue(WEST) ? 0.0F : MCC$LOW, state.getValue(DOWN) ? 0.0F : MCC$LOW,
                state.getValue(NORTH) ? 0.0F : MCC$LOW, state.getValue(EAST) ? 1.0F : MCC$HIGH, state.getValue(UP) ? 1.0F : MCC$HIGH, state.getValue(SOUTH) ? 1.0F : MCC$HIGH);
    }

    /** The core and an arm to each side it is connected to. */
    @Override
    public void addCollisionBoxToList(IBlockState state, legacyconnector.v1_12_2.net.minecraft.world.World worldIn, BlockPos pos, legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB entityBox,
            java.util.List<legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB> collidingBoxes, legacyconnector.v1_12_2.net.minecraft.entity.Entity entityIn, boolean isActualState) {
        if (mcc$ofTheGame()) {
            super.addCollisionBoxToList(state, worldIn, pos, entityBox, collidingBoxes, entityIn, isActualState);
            return;
        }
        if (!isActualState) state = state.getActualState(worldIn, pos);
        mcc$arm(pos, entityBox, collidingBoxes, MCC$LOW, MCC$LOW, MCC$LOW, MCC$HIGH, MCC$HIGH, MCC$HIGH);
        if (state.getValue(WEST)) mcc$arm(pos, entityBox, collidingBoxes, 0.0F, MCC$LOW, MCC$LOW, MCC$LOW, MCC$HIGH, MCC$HIGH);
        if (state.getValue(EAST)) mcc$arm(pos, entityBox, collidingBoxes, MCC$HIGH, MCC$LOW, MCC$LOW, 1.0F, MCC$HIGH, MCC$HIGH);
        if (state.getValue(UP)) mcc$arm(pos, entityBox, collidingBoxes, MCC$LOW, MCC$HIGH, MCC$LOW, MCC$HIGH, 1.0F, MCC$HIGH);
        if (state.getValue(DOWN)) mcc$arm(pos, entityBox, collidingBoxes, MCC$LOW, 0.0F, MCC$LOW, MCC$HIGH, MCC$LOW, MCC$HIGH);
        if (state.getValue(NORTH)) mcc$arm(pos, entityBox, collidingBoxes, MCC$LOW, MCC$LOW, 0.0F, MCC$HIGH, MCC$HIGH, MCC$LOW);
        if (state.getValue(SOUTH)) mcc$arm(pos, entityBox, collidingBoxes, MCC$LOW, MCC$LOW, MCC$HIGH, MCC$HIGH, MCC$HIGH, 1.0F);
    }

    private static void mcc$arm(BlockPos pos, legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB entityBox, java.util.List<legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB> boxes,
            double x1, double y1, double z1, double x2, double y2, double z2) {
        addCollisionBoxToList(pos, entityBox, boxes, new legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB(x1, y1, z1, x2, y2, z2));
    }
}
