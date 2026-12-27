package legacyconnector.v1_12_2.net.minecraft.block;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.material.MapColor;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyInteger;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockFaceShape;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 chorus flower: age 0-5 (the metadata), a mod's own grows by the old rules; {@link #generatePlant} makes a whole chorus tree (the modern one). */
public class BlockChorusFlower extends Block {
    public static final PropertyInteger AGE = PropertyInteger.create("age", 0, 5);

    protected BlockChorusFlower() {
        super(Material.PLANTS, MapColor.PURPLE);
        setDefaultState(blockState.getBaseState().withProperty(AGE, 0));
        setCreativeTab(CreativeTabs.DECORATIONS);
        setTickRandomly(true);
    }

    @Override
    public Item getItemDropped(IBlockState state, Random rand, int fortune) {
        return legacyconnector.v1_12_2.net.minecraft.init.Items.AIR;
    }

    /** A chorus tree at a position (the modern chorus generator: the plant column, branches and flowers). */
    public static void generatePlant(World worldIn, BlockPos pos, Random rand, int p_185603_3_) {
        var access = worldIn.mcc$access();
        if (access == null) return;
        var mp = org.kylebeep.legacyconnector.v1_12_2.bridge.Inventories1122.pos(pos);
        try {
            // through the generation region while decorating (never the live level from a worker)
            net.minecraft.world.level.block.ChorusFlowerBlock.generatePlant(access, mp, org.kylebeep.legacyconnector.core.worldgen.DrawnRandom.of(rand), p_185603_3_);
        } catch (RuntimeException e) {
            // a tree that does not fit is simply not grown
        }
    }

    /** Whether a flower can stay at the position (on end stone or a chorus plant, or hanging on exactly one plant): the game's own rule. */
    public boolean canSurvive(World worldIn, BlockPos pos) {
        var access = worldIn == null ? null : worldIn.mcc$access();
        if (access == null || pos == null) return false;
        return net.minecraft.world.level.block.Blocks.CHORUS_FLOWER.defaultBlockState()
                .canSurvive(access, org.kylebeep.legacyconnector.v1_12_2.bridge.Inventories1122.pos(pos));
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
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(AGE, Math.min(5, meta));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(AGE);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, AGE);
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess worldIn, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.util.BlockRenderLayer getRenderLayer() {
        return legacyconnector.v1_12_2.net.minecraft.util.BlockRenderLayer.CUTOUT;
    }

    /** Up while it stands on end stone or a short stem, else to the sides, one step older each time, until it is dead. */
    @Override
    public void updateTick(World worldIn, BlockPos pos, IBlockState state, Random rand) {
        if (mcc$vanilla != null) {
            super.updateTick(worldIn, pos, state, rand);
            return;
        }
        if (!canSurvive(worldIn, pos)) {
            worldIn.destroyBlock(pos, true);
            return;
        }
        BlockPos up = pos.up();
        if (!worldIn.isAirBlock(up) || up.getY() >= 256) return;
        int age = state.getValue(AGE);
        if (age >= 5 || !legacyconnector.v1_12_2.net.minecraftforge.common.ForgeHooks.onCropsGrowPre(worldIn, up, state, rand.nextInt(1) == 0)) return;
        boolean grow = false, onEndStone = false;
        IBlockState below = worldIn.getBlockState(pos.down());
        if (below.getBlock() == legacyconnector.v1_12_2.net.minecraft.init.Blocks.END_STONE) {
            grow = true;
        } else if (below.getBlock() == legacyconnector.v1_12_2.net.minecraft.init.Blocks.CHORUS_PLANT) {
            int stem = 1;
            for (int i = 0; i < 4; i++) {
                Block block = worldIn.getBlockState(pos.down(stem + 1)).getBlock();
                if (block != legacyconnector.v1_12_2.net.minecraft.init.Blocks.CHORUS_PLANT) {
                    if (block == legacyconnector.v1_12_2.net.minecraft.init.Blocks.END_STONE) onEndStone = true;
                    break;
                }
                stem++;
            }
            if (stem < 2 || rand.nextInt(onEndStone ? 5 : 4) >= stem) grow = true;
        } else if (below.getMaterial() == Material.AIR) {
            grow = true;
        }
        if (grow && areAllNeighborsEmpty(worldIn, up, null) && worldIn.isAirBlock(pos.up(2))) {
            mcc$placePlant(worldIn, pos);
            placeGrownFlower(worldIn, up, age);
        } else if (age < 4) {
            int tries = rand.nextInt(4);
            boolean grown = false;
            if (onEndStone) tries++;
            for (int i = 0; i < tries; i++) {
                EnumFacing side = EnumFacing.Plane.HORIZONTAL.random(rand);
                BlockPos p = pos.offset(side);
                if (worldIn.isAirBlock(p) && worldIn.isAirBlock(p.down()) && areAllNeighborsEmpty(worldIn, p, side.getOpposite())) {
                    placeGrownFlower(worldIn, p, age + 1);
                    grown = true;
                }
            }
            if (grown) mcc$placePlant(worldIn, pos);
            else placeDeadFlower(worldIn, pos);
        } else if (age == 4) {
            placeDeadFlower(worldIn, pos);
        }
        legacyconnector.v1_12_2.net.minecraftforge.common.ForgeHooks.onCropsGrowPost(worldIn, pos, state, worldIn.getBlockState(pos));
    }

    /** The stem left behind; the game now keeps its arms in the state, where the old one worked them out while drawing. */
    private static void mcc$placePlant(World world, BlockPos pos) {
        world.setBlockState(pos, legacyconnector.v1_12_2.net.minecraft.init.Blocks.CHORUS_PLANT.getDefaultState(), 2);
        var access = world.mcc$access();
        if (access == null) return;
        var at = org.kylebeep.legacyconnector.v1_12_2.bridge.Inventories1122.pos(pos);
        var plant = access.getBlockState(at);
        if (plant.is(net.minecraft.world.level.block.Blocks.CHORUS_PLANT)) {
            access.setBlock(at, net.minecraft.world.level.block.ChorusPlantBlock.getStateWithConnections(access, at, plant), 2);
        }
    }

    private void placeGrownFlower(World worldIn, BlockPos pos, int age) {
        worldIn.setBlockState(pos, getDefaultState().withProperty(AGE, age), 2);
        worldIn.playEvent(1033, pos, 0);
    }

    private void placeDeadFlower(World worldIn, BlockPos pos) {
        worldIn.setBlockState(pos, getDefaultState().withProperty(AGE, 5), 2);
        worldIn.playEvent(1034, pos, 0);
    }

    private static boolean areAllNeighborsEmpty(World worldIn, BlockPos pos, EnumFacing except) {
        for (EnumFacing side : EnumFacing.Plane.HORIZONTAL) if (side != except && !worldIn.isAirBlock(pos.offset(side))) return false;
        return true;
    }

    @Override
    public boolean canPlaceBlockAt(World worldIn, BlockPos pos) {
        return super.canPlaceBlockAt(worldIn, pos) && canSurvive(worldIn, pos);
    }

    @Override
    public void neighborChanged(IBlockState state, World worldIn, BlockPos pos, Block blockIn, BlockPos fromPos) {
        if (mcc$tellGame(worldIn, pos, blockIn, fromPos)) return;
        if (!canSurvive(worldIn, pos)) worldIn.scheduleUpdate(pos, this, 1);
    }

    /** Broken by hand it drops itself, whatever its age. */
    @Override
    public void harvestBlock(World worldIn, legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player, BlockPos pos, IBlockState state,
            legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity te, legacyconnector.v1_12_2.net.minecraft.item.ItemStack stack) {
        super.harvestBlock(worldIn, player, pos, state, te, stack);
        if (mcc$vanilla == null) spawnAsEntity(worldIn, pos, new legacyconnector.v1_12_2.net.minecraft.item.ItemStack(Item.getItemFromBlock(this)));
    }
}
