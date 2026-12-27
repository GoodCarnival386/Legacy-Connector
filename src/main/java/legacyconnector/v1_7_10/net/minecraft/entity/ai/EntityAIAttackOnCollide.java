package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.pathfinding.PathEntity;
import legacyconnector.v1_7_10.net.minecraft.pathfinding.PathPoint;
import legacyconnector.v1_7_10.net.minecraft.util.MathHelper;

/**
 * Melee: walks to the attack target and hits it in reach (a target class, if given, limits what it attacks). Written out as 1.7.10 had it: the reach
 * grows with twice the mob's width, so a wide mob hits from further away than with the modern goal, which measures from the edge of its box.
 */
public class EntityAIAttackOnCollide extends GoalTask {
    EntityCreature attacker;
    int attackTick;
    /** Ticks since which a raised shield, which 1.7.10 did not have, was not hit again; the modern game wears it down with every hit. */
    private int mcc$shieldTicks;
    double speedTowardsTarget;
    boolean longMemory;
    PathEntity entityPathEntity;
    Class<?> classTarget;
    private final boolean mcc$absolute;
    private int field_75445_i;
    private double field_151497_i;
    private double field_151495_j;
    private double field_151496_k;
    private int failedPathFindingPenalty;

    /** 1.5.2 form: the owner is an EntityLiving, speeds are floats. */
    public EntityAIAttackOnCollide(EntityLiving e, float speed, boolean m) {
        this(mcc$creature(e), null, speed, m, true);
    }

    public EntityAIAttackOnCollide(EntityLiving e, Class<?> cls, float speed, boolean m) {
        this(mcc$creature(e), cls, speed, m, true);
    }

    public EntityAIAttackOnCollide(EntityCreature entity, Class<?> targetClass, double speed, boolean longMemory) {
        this(entity, targetClass, speed, longMemory, false);
    }

    public EntityAIAttackOnCollide(EntityCreature entity, double speed, boolean longMemory) {
        this(entity, null, speed, longMemory, false);
    }

    private EntityAIAttackOnCollide(EntityCreature entity, Class<?> targetClass, double speed, boolean longMemory, boolean absolute) {
        super(entity, 3);
        this.attacker = entity;
        this.classTarget = targetClass;
        this.speedTowardsTarget = speed;
        this.longMemory = longMemory;
        this.mcc$absolute = absolute;
    }

    /** The square of the distance a blow reaches: the width of the target counts since 1.6 (speeds that are not factors: 1.5.2 and older). */
    public static double mcc$reach(float width, float target, boolean upTo152) {
        return width * 2.0F * width * 2.0F + (upTo152 ? 0.0F : target);
    }

    @Override
    public boolean shouldExecute() {
        EntityLivingBase target = attacker == null ? null : attacker.getAttackTarget();
        if (target == null || !target.isEntityAlive()) return false;
        if (classTarget != null && !classTarget.isInstance(target)) return false;
        if (--field_75445_i > 0) return true;
        entityPathEntity = attacker.getNavigator().getPathToEntityLiving(target);
        field_75445_i = 4 + attacker.getRNG().nextInt(7);
        return entityPathEntity != null;
    }

    @Override
    public boolean continueExecuting() {
        EntityLivingBase target = attacker.getAttackTarget();
        if (target == null || !target.isEntityAlive()) return false;
        if (!longMemory) return !attacker.getNavigator().noPath();
        return attacker.isWithinHomeDistance(MathHelper.floor_double(target.mcc$x()), MathHelper.floor_double(target.mcc$y()), MathHelper.floor_double(target.mcc$z()));
    }

    @Override
    public void startExecuting() {
        attacker.getNavigator().setPath(entityPathEntity, mcc$pace(speedTowardsTarget, mcc$absolute));
        field_75445_i = 0;
    }

    @Override
    public void resetTask() {
        attacker.getNavigator().clearPathEntity();
    }

    @Override
    public void updateTask() {
        EntityLivingBase target = attacker.getAttackTarget();
        if (target == null) return; // gone since the task was asked: 1.7.10 kept it for the tick
        attacker.getLookHelper().setLookPositionWithEntity(target, 30.0F, 30.0F);
        double feet = Entity.mcc$get$boundingBox(target).minY;
        double distance = attacker.getDistanceSq(target.mcc$x(), feet, target.mcc$z());
        double reach = mcc$reach(Entity.mcc$get$width(attacker), Entity.mcc$get$width(target), mcc$absolute);
        --field_75445_i;
        if ((longMemory || attacker.getEntitySenses().canSee(target)) && field_75445_i <= 0
                && (field_151497_i == 0.0D && field_151495_j == 0.0D && field_151496_k == 0.0D
                        || target.getDistanceSq(field_151497_i, field_151495_j, field_151496_k) >= 1.0D || attacker.getRNG().nextFloat() < 0.05F)) {
            field_151497_i = target.mcc$x();
            field_151495_j = feet;
            field_151496_k = target.mcc$z();
            field_75445_i = failedPathFindingPenalty + 4 + attacker.getRNG().nextInt(7);
            PathEntity path = attacker.getNavigator().getPath();
            PathPoint end = path == null ? null : path.getFinalPathPoint();
            if (end != null && target.getDistanceSq(end.xCoord, end.yCoord, end.zCoord) < 1.0D) failedPathFindingPenalty = 0;
            else failedPathFindingPenalty += 10;
            if (distance > 1024.0D) field_75445_i += 10;
            else if (distance > 256.0D) field_75445_i += 5;
            if (!attacker.getNavigator().tryMoveToEntityLiving(target, mcc$pace(speedTowardsTarget, mcc$absolute))) field_75445_i += 15;
        }
        attackTick = Math.max(attackTick - 1, 0);
        // the count never held a hit back in 1.7.10 (it is at most 20): the time the target cannot be hurt again does
        if (mcc$shieldTicks > 0) --mcc$shieldTicks;
        boolean shielded = target.mcc$entity instanceof net.minecraft.world.entity.LivingEntity living && living.isBlocking();
        if (distance <= reach && attackTick <= 20 && !(shielded && mcc$shieldTicks > 0)) {
            attackTick = 20;
            mcc$shieldTicks = 20;
            if (attacker.getHeldItem() != null) attacker.swingItem();
            attacker.attackEntityAsMob(target);
        }
    }
}
