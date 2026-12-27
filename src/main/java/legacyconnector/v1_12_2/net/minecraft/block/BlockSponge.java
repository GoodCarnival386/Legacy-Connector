package legacyconnector.v1_12_2.net.minecraft.block;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyBool;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;
import legacyconnector.v1_12_2.net.minecraft.util.Tuple;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 sponge: dry or wet (metadata 1). The game's own sponge soaks up water as the modern one; a mod's does it here. */
public class BlockSponge extends Block {
    public static final PropertyBool WET = PropertyBool.create("wet");

    protected BlockSponge() {
        super(Material.SPONGE);
        setDefaultState(blockState.getBaseState().withProperty(WET, false));
        setCreativeTab(CreativeTabs.BUILDING_BLOCKS);
    }

    @Override
    public String getLocalizedName() {
        return legacyconnector.v1_12_2.net.minecraft.util.text.translation.I18n.translateToLocal(getTranslationKey() + ".dry.name");
    }

    @Override
    public int damageDropped(IBlockState state) {
        return state.getValue(WET) ? 1 : 0;
    }

    @Override
    public void getSubBlocks(CreativeTabs itemIn, NonNullList<ItemStack> items) {
        items.add(new ItemStack(this, 1, 0));
        items.add(new ItemStack(this, 1, 1));
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(WET, (meta & 1) == 1);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(WET) ? 1 : 0;
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, WET);
    }

    @Override
    public void onBlockAdded(World worldIn, BlockPos pos, IBlockState state) {
        if (org.kylebeep.legacyconnector.v1_12_2.bridge.VanillaSwap1122.superToVanilla(this)) return; // a swapped vanilla block's super call
        tryAbsorb(worldIn, pos, state);
    }

    @Override
    public void neighborChanged(IBlockState state, World worldIn, BlockPos pos, Block blockIn, BlockPos fromPos) {
        if (mcc$tellGame(worldIn, pos, blockIn, fromPos)) return;
        if (org.kylebeep.legacyconnector.v1_12_2.bridge.VanillaSwap1122.superToVanilla(this)) return; // a swapped vanilla block's super call
        tryAbsorb(worldIn, pos, state);
    }

    /** A dry sponge takes the water around it and is wet. */
    protected void tryAbsorb(World worldIn, BlockPos pos, IBlockState state) {
        if (state.getValue(WET) || !absorb(worldIn, pos)) return;
        worldIn.setBlockState(pos, state.withProperty(WET, true), 2);
        worldIn.playEvent(2001, pos, Block.getIdFromBlock(Blocks.WATER));
    }

    /** Takes water up to seven steps away, and stops after the place that made it more than 64 blocks. */
    private boolean absorb(World worldIn, BlockPos pos) {
        Queue<Tuple<BlockPos, Integer>> open = new LinkedList<>();
        List<BlockPos> taken = new ArrayList<>();
        open.add(new Tuple<>(pos, 0));
        int count = 0;
        while (!open.isEmpty() && count <= 64) {
            Tuple<BlockPos, Integer> next = open.poll();
            int steps = next.getSecond();
            for (EnumFacing side : EnumFacing.values()) {
                BlockPos at = next.getFirst().offset(side);
                if (worldIn.getBlockState(at).getMaterial() != Material.WATER) continue;
                worldIn.setBlockState(at, Blocks.AIR.getDefaultState(), 2);
                taken.add(at);
                ++count;
                if (steps < 6) open.add(new Tuple<>(at, steps + 1));
            }
        }
        for (BlockPos at : taken) worldIn.notifyNeighborsOfStateChange(at, Blocks.AIR, false);
        return count > 0;
    }

    /** A wet sponge drips from its free sides. */
    @Override
    public void randomDisplayTick(legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState stateIn, legacyconnector.v1_12_2.net.minecraft.world.World worldIn,
            legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos, java.util.Random rand) {
        if (org.kylebeep.legacyconnector.v1_12_2.bridge.VanillaSwap1122.superToVanilla(this)) return; // a swapped vanilla block's super call
        if (!stateIn.getValue(WET)) return;
        var side = legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.random(rand);
        if (side == legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.UP || worldIn.getBlockState(pos.offset(side)).isTopSolid()) return;
        double px = pos.getX();
        double py = pos.getY();
        double pz = pos.getZ();
        if (side == legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.DOWN) {
            py -= 0.05D;
            px += rand.nextDouble();
            pz += rand.nextDouble();
        } else {
            py += rand.nextDouble() * 0.8D;
            if (side.getAxis() == legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.Axis.X) {
                pz += rand.nextDouble();
                px += side == legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.EAST ? 1.1D : 0.05D;
            } else {
                px += rand.nextDouble();
                pz += side == legacyconnector.v1_12_2.net.minecraft.util.EnumFacing.SOUTH ? 1.1D : 0.05D;
            }
        }
        worldIn.spawnParticle(legacyconnector.v1_12_2.net.minecraft.util.EnumParticleTypes.DRIP_WATER, px, py, pz, 0.0D, 0.0D, 0.0D);
    }
}
