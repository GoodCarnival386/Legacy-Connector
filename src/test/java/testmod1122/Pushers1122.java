package testmod1122;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockPistonBase;
import legacyconnector.v1_12_2.net.minecraft.block.material.EnumPushReaction;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.MoverType;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityMinecartMobSpawner;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityPiston;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.SoundCategory;
import legacyconnector.v1_12_2.net.minecraft.util.SoundEvent;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A mod's pistons that add nothing of their own, a yard that remembers the moving blocks, and what stands in the way. */
public final class Pushers1122 {
    private Pushers1122() {}

    public static final class Piston extends BlockPistonBase {
        public Piston(boolean sticky) {
            super(sticky);
        }
    }

    public static final class Yard extends World {
        public final Map<BlockPos, IBlockState> states = new HashMap<>();
        public final Map<BlockPos, TileEntity> tiles = new HashMap<>();
        public final List<String> events = new ArrayList<>();
        public final List<Entity> entities = new ArrayList<>();
        public boolean powered;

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
            tiles.remove(pos);
            return true;
        }

        @Override
        public TileEntity getTileEntity(BlockPos pos) {
            return tiles.get(pos);
        }

        @Override
        public void setTileEntity(BlockPos pos, TileEntity tile) {
            tile.setWorld(this);
            tile.setPos(pos);
            tiles.put(new BlockPos(pos), tile);
        }

        @Override
        public void removeTileEntity(BlockPos pos) {
            tiles.remove(pos);
        }

        @Override
        public void addBlockEvent(BlockPos pos, Block block, int id, int param) {
            events.add(id + " " + param);
        }

        @Override
        public boolean isSidePowered(BlockPos pos, EnumFacing side) {
            return powered;
        }

        @Override
        public void neighborChanged(BlockPos pos, Block block, BlockPos from) {
            events.add("landed");
        }

        @Override
        public void notifyNeighborsOfStateChange(BlockPos pos, Block block, boolean observers) {}

        @Override
        public legacyconnector.v1_12_2.net.minecraft.world.border.WorldBorder getWorldBorder() {
            return null;
        }

        @Override
        public int getHeight() {
            return 256;
        }

        @Override
        public void playSound(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player, BlockPos pos, SoundEvent sound, SoundCategory category, float volume, float pitch) {}

        @Override
        public List getEntitiesWithinAABBExcludingEntity(Entity except, AxisAlignedBB box) {
            return entities.stream().filter(e -> e != except && e.getEntityBoundingBox().intersects(box)).toList();
        }
    }

    /** Something in the way of a block. */
    public static class Crate extends Entity {
        public AxisAlignedBB box;

        protected Crate() {
            super((World) null);
        }

        @Override
        public AxisAlignedBB getEntityBoundingBox() {
            return box;
        }

        @Override
        public EnumPushReaction getPushReaction() {
            return EnumPushReaction.NORMAL;
        }

        @Override
        public void move(MoverType type, double x, double y, double z) {
            box = box.offset(x, y, z);
        }

        @Override
        public void entityInit() {}

        @Override
        public void readEntityFromNBT(NBTTagCompound tag) {}

        @Override
        public void writeEntityToNBT(NBTTagCompound tag) {}
    }

    /** A mod's own moving block. */
    public static class Slider extends TileEntityPiston {
        public int ticks;

        public Slider() {}

        public Slider(IBlockState state, EnumFacing facing) {
            super(state, facing, true, false);
        }

        @Override
        public void update() {
            ticks++;
        }

        @Override
        public void readFromNBT(NBTTagCompound tag) {
            super.readFromNBT(tag);
            ticks = tag.getInteger("ticks");
        }

        @Override
        public NBTTagCompound writeToNBT(NBTTagCompound tag) {
            tag.setInteger("ticks", ticks);
            return super.writeToNBT(tag);
        }
    }

    public static class Nest extends EntityMinecartMobSpawner {
        public Nest(World world) {
            super(world);
        }
    }
}
