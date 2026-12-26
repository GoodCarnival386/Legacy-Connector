package testmod1122;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockChorusPlant;
import legacyconnector.v1_12_2.net.minecraft.block.BlockRailPowered;
import legacyconnector.v1_12_2.net.minecraft.block.BlockSkull;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A world of air that remembers what is done to it, and blocks of a mod that extend the game's and add nothing. */
public final class Commons1122 {
    private Commons1122() {}

    public static final class Yard extends World {
        public final Map<BlockPos, IBlockState> states = new HashMap<>();
        public final Map<BlockPos, TileEntity> tiles = new HashMap<>();
        public final Set<BlockPos> powered = new HashSet<>();
        public final List<String> done = new ArrayList<>();
        public final List<Entity> entities = new ArrayList<>();
        /** Blocks north of this see the sky. */
        public int roofFrom = Integer.MAX_VALUE;

        public Yard() {
            super((net.minecraft.world.level.LevelAccessor) null);
        }

        @Override
        public IBlockState getBlockState(BlockPos pos) {
            return states.getOrDefault(pos, Blocks.AIR.getDefaultState());
        }

        @Override
        public boolean setBlockState(BlockPos pos, IBlockState state, int flags) {
            states.put(new BlockPos(pos), state);
            return true;
        }

        @Override
        public boolean isAirBlock(BlockPos pos) {
            return getBlockState(pos).getBlock() == Blocks.AIR;
        }

        @Override
        public boolean isBlockPowered(BlockPos pos) {
            return powered.contains(pos);
        }

        @Override
        public boolean isBlockLoaded(BlockPos pos) {
            return true;
        }

        @Override
        public boolean isAreaLoaded(BlockPos center, int radius) {
            return true;
        }

        @Override
        public boolean canSeeSky(BlockPos pos) {
            return pos.getZ() < roofFrom;
        }

        @Override
        public TileEntity getTileEntity(BlockPos pos) {
            return tiles.get(pos);
        }

        @Override
        public boolean destroyBlock(BlockPos pos, boolean drop) {
            done.add("destroyed " + drop);
            return setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
        }

        @Override
        public void scheduleUpdate(BlockPos pos, Block block, int delay) {
            done.add("again in " + delay);
        }

        @Override
        public void addBlockEvent(BlockPos pos, Block block, int id, int parameter) {
            done.add("event " + id);
        }

        @Override
        public void notifyBlockUpdate(BlockPos pos, IBlockState before, IBlockState after, int flags) {
            done.add("told " + flags);
        }

        @Override
        public void notifyNeighborsOfStateChange(BlockPos pos, Block block, boolean observers) {}

        @Override
        public List getEntitiesWithinAABB(Class type, AxisAlignedBB box) {
            return entities.stream().filter(type::isInstance).toList();
        }
    }

    public static final class Rail extends BlockRailPowered {
        public boolean signal(World world, BlockPos pos, boolean forward) {
            return findPoweredRailSignal(world, pos, world.getBlockState(pos), forward, 0);
        }

        public void told(World world, BlockPos pos) {
            updateState(world.getBlockState(pos), world, pos, this);
        }
    }

    public static final class Plant extends BlockChorusPlant {
        public void tick(World world, BlockPos pos) {
            updateTick(world, pos, world.getBlockState(pos), new Random(1));
        }
    }

    public static final class Skull extends BlockSkull {
        public boolean fits(World world, BlockPos pos) {
            return getWitherBasePattern().match(world, pos) != null;
        }
    }

    /** Something that is sent elsewhere. */
    public static class Traveller extends Entity {
        public double[] sent;

        protected Traveller() {
            super((World) null);
        }

        @Override
        public void setPositionAndUpdate(double x, double y, double z) {
            sent = new double[] {x, y, z};
        }

        @Override
        public void entityInit() {}

        @Override
        public void readEntityFromNBT(NBTTagCompound compound) {}

        @Override
        public void writeEntityToNBT(NBTTagCompound compound) {}
    }
}
