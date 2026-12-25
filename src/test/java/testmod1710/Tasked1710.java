package testmod1710;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityMob;
import legacyconnector.v1_7_10.net.minecraft.pathfinding.PathEntity;
import legacyconnector.v1_7_10.net.minecraft.pathfinding.PathNavigate;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A mod's mob that writes down what its AI tasks ask of it: its dice, its path finder and its hits. */
public class Tasked1710 extends EntityMob {
    /** Every number falls to the lowest one; what was asked for is written down. */
    public final List<Integer> dice = new ArrayList<>();
    public final List<Double> speeds = new ArrayList<>();
    public EntityLivingBase target;
    public EntityLivingBase attacker;
    public int hits;
    private Random random;
    private PathNavigate paths;

    public Tasked1710(World world) {
        super(world);
    }

    @Override
    public Random getRNG() {
        if (dice == null) return super.getRNG(); // the parent's constructor asks already
        if (random == null) {
            random = new Random() {
                @Override
                public int nextInt(int bound) {
                    dice.add(bound);
                    return 0;
                }

                @Override
                public float nextFloat() {
                    return 0.0F;
                }
            };
        }
        return random;
    }

    /** One place is as good as another: the test's level has no light. */
    @Override
    public float getBlockPathWeight(int x, int y, int z) {
        return 0.0F;
    }

    @Override
    public PathNavigate getNavigator() {
        if (paths == null) {
            paths = new PathNavigate(this, null) {
                @Override
                public PathEntity getPathToEntityLiving(Entity to) {
                    return null;
                }

                @Override
                public boolean tryMoveToEntityLiving(Entity to, double speed) {
                    return speeds.add(speed);
                }

                @Override
                public boolean tryMoveToXYZ(double x, double y, double z, double speed) {
                    return speeds.add(speed);
                }

                @Override
                public PathEntity getPath() {
                    return null;
                }
            };
        }
        return paths;
    }

    @Override
    public EntityLivingBase getAttackTarget() {
        return target;
    }

    @Override
    public EntityLivingBase getAITarget() {
        return attacker;
    }

    @Override
    public boolean attackEntityAsMob(Entity victim) {
        hits++;
        return true;
    }
}
