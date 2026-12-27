package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.properties.IProperty;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyInteger;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A mod's block whose tint is no metadata: its tile entity keeps it, getActualState reads it back. Remembers what its callbacks saw. */
public class Tinted1122 extends Block {
    public static final PropertyInteger POWER = PropertyInteger.create("power", 0, 15);
    public static final PropertyInteger TINT = PropertyInteger.create("tint", 0, 3);
    public IBlockState given;
    public IBlockState read;
    public IBlockState beside;

    public Tinted1122() {
        super(Material.CIRCUITS);
    }

    @Override
    public BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, new IProperty[] {POWER, TINT});
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(POWER);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(POWER, meta);
    }

    @Override
    public boolean hasTileEntity(IBlockState state) {
        return true;
    }

    @Override
    public IBlockState getActualState(IBlockState state, IBlockAccess world, BlockPos pos) {
        return state.withProperty(TINT, 2);
    }

    @Override
    public void neighborChanged(IBlockState state, World world, BlockPos pos, Block from, BlockPos fromPos) {
        given = state;
        read = world.getBlockState(pos);
        beside = world.getBlockState(pos.up());
    }
}
