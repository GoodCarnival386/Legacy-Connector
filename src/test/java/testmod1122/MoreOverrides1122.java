package testmod1122;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockFalling;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.Mirror;
import legacyconnector.v1_12_2.net.minecraft.util.Rotation;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** Blocks and a machine of a mod with overrides the old game or its Forge called. */
public final class MoreOverrides1122 {
    private MoreOverrides1122() {}

    /** Answers a neighbour's change by telling the blocks around it of one of its own. */
    public static class Echo extends Block {
        public int told;

        public Echo() {
            super(Material.ROCK);
        }

        @Override
        public void observedNeighborChange(IBlockState state, World world, BlockPos pos, Block changed, BlockPos from) {
            told++;
            world.updateObservingBlocksAt(pos, this);
        }
    }

    /** A machine that keeps its side in its data. */
    public static class Machine extends TileEntity {
        public EnumFacing side = EnumFacing.DOWN;

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            super.readFromNBT(tag);
            side = EnumFacing.byIndex(tag.getInteger("side"));
        }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound tag) {
            tag.setInteger("side", side.getIndex());
            return super.writeToNBT(tag);
        }

        @Override
        public void mirror(Mirror mirror) {
            side = mirror.mirror(side);
        }

        @Override
        public void rotate(Rotation rotation) {
            side = rotation.rotate(side);
        }
    }

    public static class MachineBlock extends Block {
        public MachineBlock() {
            super(Material.IRON);
        }

        @Override
        public boolean hasTileEntity(IBlockState state) {
            return true;
        }

        @Override
        public TileEntity createTileEntity(World world, IBlockState state) {
            return new Machine();
        }
    }

    public static class Lamp extends BlockFalling {
        public final List<String> heard = new ArrayList<>();

        public Lamp() {
            super(Material.IRON);
        }

        @Override
        public void onEndFalling(World world, BlockPos pos, IBlockState fallen, IBlockState hit) {
            heard.add("landed " + pos.getY() + " " + (fallen.getBlock() == this) + " " + (hit.getMaterial() == Material.WATER));
        }

        @Override
        public void onBroken(World world, BlockPos pos) {
            heard.add("broke " + pos.getY());
        }
    }

    /** Says itself whether a chest under it opens. */
    public static class Lid extends Block {
        public final boolean shut;

        public Lid(boolean shut) {
            super(Material.GLASS);
            this.shut = shut;
        }

        @Override
        public boolean doesSideBlockChestOpening(IBlockState state, IBlockAccess world, BlockPos pos, EnumFacing side) {
            return side == EnumFacing.DOWN && shut;
        }
    }

    /** Of rock, but holds water. */
    public static class Basin extends Block {
        public final Boolean water;

        public Basin(Boolean water) {
            super(Material.ROCK);
            this.water = water;
        }

        @Override
        public Boolean isAABBInsideMaterial(World world, BlockPos pos, AxisAlignedBB box, Material material) {
            return material == Material.WATER ? water : null;
        }
    }
}
