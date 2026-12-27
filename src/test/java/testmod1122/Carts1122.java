package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.block.BlockFarmland;
import legacyconnector.v1_12_2.net.minecraft.block.BlockRedstoneRepeater;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityMinecartFurnace;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityMinecartTNT;
import legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityGuardian;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A mod's furnace cart, TNT cart, guardian, farmland and repeater that add nothing of their own. */
public final class Carts1122 {
    private Carts1122() {}

    public static class Stoker extends EntityMinecartFurnace {
        public Stoker(World world) {
            super(world);
        }

        public void drag() {
            applyDrag();
        }
    }

    public static class Blaster extends EntityMinecartTNT {
        public Blaster(World world) {
            super(world);
        }

        public void blow(double speedSquared) {
            explodeCart(speedSquared);
        }
    }

    public static class Hauler extends legacyconnector.v1_12_2.net.minecraft.entity.item.EntityMinecartChest {
        public Hauler(World world) {
            super(world);
        }

        public void drag() {
            applyDrag();
        }
    }

    public static class Seat extends legacyconnector.v1_12_2.net.minecraft.entity.item.EntityMinecartEmpty {
        public Seat(World world) {
            super(world);
        }
    }

    public static class Warden extends EntityGuardian {
        public Warden(World world) {
            super(world);
        }

        public boolean anyLight() {
            return isValidLightLevel();
        }
    }

    public static class Field extends BlockFarmland {}

    public static class Relay extends BlockRedstoneRepeater {
        public int told;

        public Relay() {
            super(false);
        }

        @Override
        public void notifyNeighbors(World world, BlockPos pos, IBlockState state) {
            told++;
        }
    }
}
