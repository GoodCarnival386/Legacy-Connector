package testmod1122;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.MoverType;
import legacyconnector.v1_12_2.net.minecraft.entity.boss.EntityDragon;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityXPOrb;
import legacyconnector.v1_12_2.net.minecraft.util.EnumParticleTypes;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.GameRules;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A mod's dragon that leaves its death to the game's class, and a world that notes what it does. */
public final class Dragons1122 {
    /** Made without a constructor: call {@link #reset} first. */
    public static class Land extends World {
        public int experience;
        public List<String> log;

        protected Land() { super((net.minecraft.world.level.LevelAccessor) null); }

        public Land reset() {
            experience = 0;
            log = new ArrayList<>();
            return this;
        }

        @Override public GameRules getGameRules() { return new GameRules(); }
        @Override public boolean spawnEntity(Entity entity) {
            experience += ((EntityXPOrb) entity).getXpValue();
            return true;
        }
        @Override public void playBroadcastSound(int id, BlockPos pos, int data) { log.add("broadcast " + id); }
        @Override public void spawnParticle(EnumParticleTypes type, double x, double y, double z, double vx, double vy, double vz, int... args) {
            log.add(type.name());
        }
    }

    public static class Dragon extends EntityDragon {
        public Land land;
        public double risen;
        public int gone;

        public Dragon(World world) { super(world); }
        @Override public World mcc$world() { return land != null ? land : super.mcc$world(); }
        @Override public void move(MoverType type, double x, double y, double z) { risen += y; }
        @Override public void setDead() { gone++; }
    }
}
