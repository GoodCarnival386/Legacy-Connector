package testmod1710;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.entity.boss.EntityWither;
import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityItem;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityGhast;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntitySilverfish;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityWitch;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityBat;
import legacyconnector.v1_7_10.net.minecraft.entity.projectile.EntityWitherSkull;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.world.Explosion;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A mod's witch, wither, ghast, silverfish, bat and skull that change nothing; what they drop is written down instead of spawned. */
public final class Casters1710 {
    private Casters1710() {}

    /** What the mobs dropped. */
    public static final List<Item> DROPS = new ArrayList<>();

    private static EntityItem drop(Item item) {
        DROPS.add(item);
        return null;
    }

    public static class Witch extends EntityWitch {
        public Witch(World world) {
            super(world);
        }

        @Override
        public EntityItem dropItem(Item item, int count) {
            return drop(item);
        }

        public void die(int looting) {
            dropFewItems(true, looting);
        }
    }

    public static class Ghast extends EntityGhast {
        public Ghast(World world) {
            super(world);
        }

        @Override
        public EntityItem dropItem(Item item, int count) {
            return drop(item);
        }

        public void die(int looting) {
            dropFewItems(true, looting);
        }
    }

    public static class Wither extends EntityWither {
        public Wither(World world) {
            super(world);
        }

        @Override
        public EntityItem dropItem(Item item, int count) {
            return drop(item);
        }

        public void die() {
            dropFewItems(true, 0);
        }

        public void think() {
            updateAITasks();
        }
    }

    public static class Silverfish extends EntitySilverfish {
        public Silverfish(World world) {
            super(world);
        }
    }

    public static class Bat extends EntityBat {
        public Bat(World world) {
            super(world);
        }
    }

    public static class Skull extends EntityWitherSkull {
        public Skull(World world) {
            super(world);
        }

        public float drag() {
            return getMotionFactor();
        }
    }

    /** Its explosion spares the block it names and finds every other one as hard as 7. */
    public static class Charge extends EntityWitherSkull {
        public Block spared;

        public Charge(World world) {
            super(world);
        }

        @Override
        public boolean func_145774_a(Explosion explosion, World world, int x, int y, int z, Block block, float power) {
            return block != spared;
        }

        @Override
        public float getExplosionResistance(Explosion explosion, World world, int x, int y, int z, Block block) {
            return 7.0F;
        }
    }
}
