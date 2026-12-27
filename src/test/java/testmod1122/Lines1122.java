package testmod1122;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockTripWire;
import legacyconnector.v1_12_2.net.minecraft.block.BlockTripWireHook;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityBoat;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityFireworkRocket;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.util.SoundCategory;
import legacyconnector.v1_12_2.net.minecraft.util.SoundEvent;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A mod's trip wire and hook that add nothing of their own, a yard for them, and a mod's boat and rocket. */
public final class Lines1122 {
    private Lines1122() {}

    public static final class Wire extends BlockTripWire {}

    public static final class Hook extends BlockTripWireHook {}

    public static class Skiff extends EntityBoat {
        public Skiff(World world) {
            super(world);
        }

        public void row() {
            controlBoat();
        }

        public void drift() {
            updateMotion();
        }

        public void glideOn() {
            tickLerp();
        }

        @Override
        public boolean isBeingRidden() {
            return true;
        }
    }

    public static class Rocket extends EntityFireworkRocket {
        public Rocket(World world) {
            super(world);
        }
    }

    public static final class Yard extends World {
        public final Map<BlockPos, IBlockState> states = new HashMap<>();
        public final List<String> done = new ArrayList<>();
        public final List<Entity> entities = new ArrayList<>();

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
        public void scheduleUpdate(BlockPos pos, Block block, int delay) {
            done.add("again in " + delay);
        }

        @Override
        public void notifyNeighborsOfStateChange(BlockPos pos, Block block, boolean observers) {}

        @Override
        public void playSound(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player, BlockPos pos, SoundEvent sound, SoundCategory category, float volume, float pitch) {
            done.add("sound " + pitch);
        }

        @Override
        public List getEntitiesWithinAABBExcludingEntity(Entity except, AxisAlignedBB box) {
            return entities;
        }
    }
}
