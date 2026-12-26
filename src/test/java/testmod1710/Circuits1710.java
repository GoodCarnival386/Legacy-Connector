package testmod1710;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.BlockJukebox;
import legacyconnector.v1_7_10.net.minecraft.block.BlockMushroom;
import legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneRepeater;
import legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneWire;
import legacyconnector.v1_7_10.net.minecraft.block.BlockSlab;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.init.Blocks;
import legacyconnector.v1_7_10.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** Circuits of a mod that extend the game's and add nothing, in a world that tells the neighbours and remembers what is asked of it. */
public final class Circuits1710 {
    private Circuits1710() {}

    public static final class Bench extends Broken1710.Yard {
        public final Map<List<Integer>, Integer> power = new HashMap<>();
        public final List<String> ticks = new ArrayList<>();
        public final List<String> sounds = new ArrayList<>();
        public final List<Entity> spawned = new ArrayList<>();
        public TileEntity tile;

        /** Air where nothing was put. */
        @Override
        public Block getBlock(int x, int y, int z) {
            return blocks.getOrDefault(List.of(x, y, z), Blocks.air);
        }

        @Override
        public void notifyBlocksOfNeighborChange(int x, int y, int z, Block block) {
            int[][] around = {{-1, 0, 0}, {1, 0, 0}, {0, -1, 0}, {0, 1, 0}, {0, 0, -1}, {0, 0, 1}};
            for (int[] d : around) {
                if (getBlock(x + d[0], y + d[1], z + d[2]) instanceof BlockRedstoneWire wire) wire.onNeighborBlockChange(this, x + d[0], y + d[1], z + d[2], block);
            }
        }

        @Override
        public int getStrongestIndirectPower(int x, int y, int z) {
            return power.getOrDefault(List.of(x, y, z), 0);
        }

        @Override
        public int getIndirectPowerLevelTo(int x, int y, int z, int side) {
            return power.getOrDefault(List.of(x, y, z), 0);
        }

        @Override
        public boolean isBlockTickScheduledThisTick(int x, int y, int z, Block block) {
            return false;
        }

        @Override
        public void scheduleBlockUpdateWithPriority(int x, int y, int z, Block block, int delay, int priority) {
            ticks.add(x + "," + y + "," + z + " in " + delay + " at " + priority);
        }

        @Override
        public void playSoundEffect(double x, double y, double z, String name, float volume, float pitch) {
            sounds.add(name);
        }

        @Override
        public void playAuxSFX(int type, int x, int y, int z, int data) {
            sounds.add("aux " + type);
        }

        @Override
        public void playRecord(String name, int x, int y, int z) {
            sounds.add("record " + name);
        }

        @Override
        public TileEntity getTileEntity(int x, int y, int z) {
            return tile;
        }

        @Override
        public boolean spawnEntityInWorld(Entity entity) {
            return spawned.add(entity);
        }
    }

    public static final class Wire extends BlockRedstoneWire {}

    public static final class Repeater extends BlockRedstoneRepeater {
        public Repeater() {
            super(false);
        }
    }

    public static final class Slab extends BlockSlab {
        public Slab() {
            super(false, Material.rock);
        }
    }

    public static final class Jukebox extends BlockJukebox {}

    /** Grows anywhere. */
    public static final class Mushroom extends BlockMushroom {
        @Override
        public boolean canBlockStay(World world, int x, int y, int z) {
            return true;
        }
    }

    /** Always the lowest number. */
    public static final class Zero extends Random {
        @Override
        public int nextInt(int bound) {
            return 0;
        }

        @Override
        public float nextFloat() {
            return 0.0F;
        }
    }
}
