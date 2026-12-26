package testmod1710;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.boss.EntityDragon;
import legacyconnector.v1_7_10.net.minecraft.entity.effect.EntityLightningBolt;
import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityXPOrb;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntitySpider;
import legacyconnector.v1_7_10.net.minecraft.potion.PotionEffect;
import legacyconnector.v1_7_10.net.minecraft.util.AxisAlignedBB;
import legacyconnector.v1_7_10.net.minecraft.world.GameRules;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A mod's dragon, lightning and spider that extend the game's, and a world that notes what they do to it. */
public final class Endings1710 {
    private Endings1710() {}

    /** Made without a constructor: call {@link #reset} first. */
    public static class Land extends GridWorld1710 {
        public int experience;
        public boolean fires;
        public List<Entity> near;
        public AxisAlignedBB asked;

        @Override
        public Land reset() {
            super.reset();
            near = new ArrayList<>();
            return this;
        }

        @Override public GameRules getGameRules() {
            return new GameRules() {
                @Override public boolean getGameRuleBooleanValue(String name) { return fires && name.equals("doFireTick"); }
            };
        }

        @Override public boolean doChunksNearChunkExist(int x, int y, int z, int range) { return true; }
        @Override public void playBroadcastSound(int type, int x, int y, int z, int data) { log.add("broadcast " + type); }

        @Override public boolean spawnEntityInWorld(Entity entity) {
            experience += ((EntityXPOrb) entity).getXpValue();
            return true;
        }

        @Override public List getEntitiesWithinAABBExcludingEntity(Entity except, AxisAlignedBB box) {
            asked = box;
            return near;
        }
    }

    public static class Dragon extends EntityDragon {
        public Land land;
        public double risen;
        public int gone;

        public Dragon(World world) { super(world); }
        @Override public World mcc$world() { return land != null ? land : super.mcc$world(); }
        @Override public void moveEntity(double x, double y, double z) { risen += y; }
        @Override public void setDead() { gone++; }
    }

    /** Does what the game's bolt does, and one thing more. */
    public static class Bolt extends EntityLightningBolt {
        public int updates;

        public Bolt(World world, double x, double y, double z) { super(world, x, y, z); }

        @Override public void onUpdate() {
            super.onUpdate();
            updates++;
        }
    }

    public static class Spider extends EntitySpider {
        public final List<PotionEffect> given = new ArrayList<>();
        public int struck;

        public Spider(World world) { super(world); }
        @Override public void addPotionEffect(PotionEffect effect) { given.add(effect); }
        @Override public void onStruckByLightning(EntityLightningBolt bolt) { struck++; }
    }
}
