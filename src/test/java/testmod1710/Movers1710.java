package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityMinecartCommandBlock;
import legacyconnector.v1_7_10.net.minecraft.entity.ai.EntityMinecartMobSpawner;
import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityBoat;
import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityEnderEye;
import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityTNTPrimed;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.world.Explosion;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A mod's TNT, carts, boat and eye that extend the game's, and a world that notes what they do to it. */
public final class Movers1710 {
    private Movers1710() {}

    /** Made without a constructor: call {@link #reset} first. */
    public static class Land extends GridWorld1710 {
        public EntityPlayer near;

        @Override public EntityPlayer getClosestPlayer(double x, double y, double z, double distance) { return near; }
        @Override public void setEntityState(Entity entity, byte state) { log.add("state " + state); }

        @Override public Explosion createExplosion(Entity entity, double x, double y, double z, float strength, boolean smoke) {
            log.add("explosion " + strength + " " + smoke);
            return null;
        }
    }

    public static class Bomb extends EntityTNTPrimed {
        public Land land;
        public double fallen;
        public int gone;

        public Bomb(World world) { super(world); }
        @Override public World mcc$world() { return land != null ? land : super.mcc$world(); }
        @Override public void moveEntity(double x, double y, double z) { fallen -= y; }
        @Override public void setDead() { gone++; }
    }

    public static class SpawnerCart extends EntityMinecartMobSpawner {
        public Land land;

        public SpawnerCart(World world) { super(world); }
        @Override public World mcc$world() { return land != null ? land : super.mcc$world(); }
    }

    public static class CommandCart extends EntityMinecartCommandBlock {
        public CommandCart(World world) { super(world); }
    }

    public static class Raft extends EntityBoat {
        public Raft(World world) { super(world); }
    }

    public static class Eye extends EntityEnderEye {
        public Eye(World world) { super(world); }
    }
}
