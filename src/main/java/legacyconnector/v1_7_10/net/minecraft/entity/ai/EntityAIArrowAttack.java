package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.IRangedAttackMob;
import legacyconnector.v1_7_10.net.minecraft.util.MathHelper;

/** Ranged attack at an interval while the target is in range. */
public class EntityAIArrowAttack extends GoalTask {
    private final EntityLiving entityHost;
    private final IRangedAttackMob rangedAttackEntityHost;
    private EntityLivingBase attackTarget;
    private int rangedAttackTime = -1;
    private double entityMoveSpeed;
    private boolean mcc$absolute;
    private int field_75318_f;
    private int field_96561_g;
    private int maxRangedAttackTime;
    private float field_96562_i;
    private float maxAttackDistance;

    public EntityAIArrowAttack(IRangedAttackMob attacker, double speed, int interval, float range) {
        this(attacker, speed, interval, interval, range);
    }

    /** 1.5.2 / 1.4.7 form: the speed is the absolute float speed of the mob (see {@link GoalTask#mcc$multiplier}). */
    public EntityAIArrowAttack(IRangedAttackMob attacker, float speed, int interval, float range) {
        this(attacker, speed, interval, interval, range);
    }

    public EntityAIArrowAttack(IRangedAttackMob attacker, float speed, int minInterval, int maxInterval, float range) {
        this(attacker, (double) speed, minInterval, maxInterval, range);
        this.mcc$absolute = true;
    }

    public EntityAIArrowAttack(IRangedAttackMob attacker, double speed, int minInterval, int maxInterval, float range) {
        super((EntityLiving) attacker, 3);
        this.entityHost = (EntityLiving) attacker;
        this.rangedAttackEntityHost = attacker;
        this.entityMoveSpeed = speed;
        this.field_96561_g = minInterval;
        this.maxRangedAttackTime = maxInterval;
        this.field_96562_i = range;
        this.maxAttackDistance = range * range;
    }

    /** Walks up until it is in range and has seen the target for a second, then shoots: the further off, the longer it draws. */
    private void mcc$aim() {
        EntityLivingBase target = attackTarget;
        double distance = owner.getDistanceSq(target.mcc$x(), Entity.mcc$get$boundingBox(target).minY, target.mcc$z());
        boolean sees = owner.getEntitySenses().canSee(target);
        field_75318_f = sees ? field_75318_f + 1 : 0;
        if (distance <= maxAttackDistance && field_75318_f >= 20) owner.getNavigator().clearPathEntity();
        else owner.getNavigator().tryMoveToEntityLiving(target, mcc$pace(entityMoveSpeed, mcc$absolute));
        owner.getLookHelper().setLookPositionWithEntity(target, 30.0F, 30.0F);
        float part = MathHelper.sqrt_double(distance) / field_96562_i;
        if (--rangedAttackTime == 0) {
            if (distance > maxAttackDistance || !sees) return;
            rangedAttackEntityHost.attackEntityWithRangedAttack(target, Math.min(Math.max(part, 0.1F), 1.0F));
        } else if (rangedAttackTime > 0) {
            return;
        }
        rangedAttackTime = MathHelper.floor_float(part * (maxRangedAttackTime - field_96561_g) + field_96561_g);
    }

    // ------------------------------------------------------------------ the 1.2.5 task

    /** 1.2.5: what the task shoots, 1 an arrow and 2 a snowball; 0 for the later form, where the attacker shoots itself. */
    private int mcc$projectile;
    private float mcc$speed;
    private int mcc$delay;
    private int mcc$untilShot;
    private int mcc$seenFor;

    /**
     * 1.2.5 {@code EntityAIArrowAttack(attacker, speed, projectile, delay)}: the task itself walks up to the target and shoots, at up to 10 blocks. Any mob can be
     * the attacker; there was no interface to implement.
     */
    public EntityAIArrowAttack(legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase attacker, float speed, int projectile, int delay) {
        super((EntityLiving) attacker, 3);
        this.entityHost = (EntityLiving) attacker;
        this.rangedAttackEntityHost = null;
        this.mcc$old = true;
        this.mcc$speed = speed;
        this.mcc$projectile = projectile;
        this.mcc$delay = delay;
    }

    private boolean mcc$old;

    @Override
    public boolean shouldExecute() {
        EntityLivingBase target = owner == null ? null : owner.getAttackTarget();
        if (target == null) return false;
        attackTarget = target;
        return true;
    }

    @Override
    public boolean continueExecuting() {
        return shouldExecute() || !owner.getNavigator().noPath();
    }

    @Override
    public void resetTask() {
        attackTarget = null;
        if (mcc$old) return;
        field_75318_f = 0;
        rangedAttackTime = -1;
    }

    @Override
    public void updateTask() {
        if (!mcc$old) {
            mcc$aim();
            return;
        }
        var target = attackTarget;
        double distance = owner.getDistanceSq(legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$posX(target),
                legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$boundingBox(target).minY, legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$posZ(target));
        boolean sees = owner.getEntitySenses().canSee(target);
        mcc$seenFor = sees ? mcc$seenFor + 1 : 0;
        if (distance <= 100.0D && mcc$seenFor >= 20) owner.getNavigator().clearPathEntity();
        else owner.getNavigator().tryMoveToEntityLiving(target, mcc$moveSpeed());
        owner.getLookHelper().setLookPositionWithEntity(target, 30.0F, 30.0F);
        mcc$untilShot = Math.max(mcc$untilShot - 1, 0);
        if (mcc$untilShot > 0 || distance > 100.0D || !sees) return;
        mcc$shoot(target);
        mcc$untilShot = mcc$delay;
    }

    /** The old speed is absolute, the navigator's is a multiplier of the mob's own (see {@link GoalTask#mcc$multiplier}). */
    private double mcc$moveSpeed() {
        return owner.mcc$entity instanceof net.minecraft.world.entity.PathfinderMob m ? mcc$multiplier(m, mcc$speed) : mcc$speed;
    }

    private void mcc$shoot(legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase target) {
        var world = legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$worldObj(owner);
        float pitch = 1.0F / (owner.getRNG().nextFloat() * 0.4F + 0.8F);
        if (mcc$projectile == 1) {
            var arrow = new legacyconnector.v1_7_10.net.minecraft.entity.projectile.EntityArrow(world, owner, target, 1.6F, 12.0F);
            world.playSoundAtEntity(owner, "random.bow", 1.0F, pitch);
            world.spawnEntityInWorld(arrow);
        } else if (mcc$projectile == 2) {
            var ball = new legacyconnector.v1_7_10.net.minecraft.entity.projectile.EntitySnowball(world, owner);
            double dx = legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$posX(target) - legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$posX(owner);
            double dy = legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$posY(target) + target.getEyeHeight() - 1.1F
                    - legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$posY(ball);
            double dz = legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$posZ(target) - legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$posZ(owner);
            float arc = legacyconnector.v1_7_10.net.minecraft.util.MathHelper.sqrt_double(dx * dx + dz * dz) * 0.2F;
            ball.setThrowableHeading(dx, dy + arc, dz, 1.6F, 12.0F);
            world.playSoundAtEntity(owner, "random.bow", 1.0F, pitch);
            world.spawnEntityInWorld(ball);
        }
    }
}
