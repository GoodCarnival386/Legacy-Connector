package legacyconnector.v1_12_2.net.minecraft.block;

import legacyconnector.v1_12_2.net.minecraft.block.material.MapColor;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.Mirror;
import legacyconnector.v1_12_2.net.minecraft.util.Rotation;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 pumpkins and jack o'lanterns: face away from the placer (the facing is the metadata). Golems are the modern pumpkin's. */
public class BlockPumpkin extends BlockHorizontal {
    protected BlockPumpkin() {
        super(Material.GOURD, MapColor.ADOBE);
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH));
        setTickRandomly(true);
        setCreativeTab(CreativeTabs.BUILDING_BLOCKS);
    }

    private legacyconnector.v1_12_2.net.minecraft.block.state.pattern.BlockPattern snowmanBasePattern;
    private legacyconnector.v1_12_2.net.minecraft.block.state.pattern.BlockPattern golemBasePattern;

    /** Whether a pumpkin put here would finish a snow or an iron golem (a dispenser puts it there then, else onto a head). */
    public boolean canDispenserPlace(World worldIn, BlockPos pos) {
        return getSnowmanBasePattern().match(worldIn, pos) != null || getGolemBasePattern().match(worldIn, pos) != null;
    }

    private static com.google.common.base.Predicate<legacyconnector.v1_12_2.net.minecraft.block.state.BlockWorldState> mcc$is(Block block) {
        return legacyconnector.v1_12_2.net.minecraft.block.state.BlockWorldState.hasState(
                legacyconnector.v1_12_2.net.minecraft.block.state.pattern.BlockStateMatcher.forBlock(block));
    }

    protected legacyconnector.v1_12_2.net.minecraft.block.state.pattern.BlockPattern getSnowmanBasePattern() {
        if (snowmanBasePattern == null) {
            snowmanBasePattern = legacyconnector.v1_12_2.net.minecraft.block.state.pattern.FactoryBlockPattern.start().aisle(" ", "#", "#")
                    .where('#', mcc$is(legacyconnector.v1_12_2.net.minecraft.init.Blocks.SNOW)).build();
        }
        return snowmanBasePattern;
    }

    protected legacyconnector.v1_12_2.net.minecraft.block.state.pattern.BlockPattern getGolemBasePattern() {
        if (golemBasePattern == null) {
            golemBasePattern = legacyconnector.v1_12_2.net.minecraft.block.state.pattern.FactoryBlockPattern.start().aisle("~ ~", "###", "~#~")
                    .where('#', mcc$is(legacyconnector.v1_12_2.net.minecraft.init.Blocks.IRON_BLOCK))
                    .where('~', legacyconnector.v1_12_2.net.minecraft.block.state.BlockWorldState.hasState(
                            legacyconnector.v1_12_2.net.minecraft.block.state.pattern.BlockMaterialMatcher.forMaterial(Material.AIR))).build();
        }
        return golemBasePattern;
    }

    @Override
    public boolean canPlaceBlockAt(World worldIn, BlockPos pos) {
        return worldIn.getBlockState(pos).getBlock().isReplaceable(worldIn, pos) && worldIn.isSideSolid(pos.down(), EnumFacing.UP);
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
    public IBlockState getStateForPlacement(World worldIn, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta,
            EntityLivingBase placer) {
        return getDefaultState().withProperty(FACING, placer.getHorizontalFacing().getOpposite());
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(FACING, EnumFacing.byHorizontalIndex(meta));
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getHorizontalIndex();
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING);
    }
}
