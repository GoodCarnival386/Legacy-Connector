package legacyconnector.v1_12_2.net.minecraft.entity.ai;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.IRangedAttackMob;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;

/** Walks up until it is in range and has seen the target for a second, then shoots: the further off, the longer it draws. */
public class EntityAIAttackRanged extends EntityAIBase {
    private final EntityLiving entityHost;
    private final IRangedAttackMob rangedAttackEntityHost;
    private EntityLivingBase attackTarget;
    private int rangedAttackTime = -1;
    private final double entityMoveSpeed;
    private int seeTime;
    private final int attackIntervalMin;
    private final int maxRangedAttackTime;
    private final float attackRadius;
    private final float maxAttackDistance;

    public EntityAIAttackRanged(IRangedAttackMob attacker, double speed, int maxAttackTime, float maxAttackDistance) {
        this(attacker, speed, maxAttackTime, maxAttackTime, maxAttackDistance);
    }

    public EntityAIAttackRanged(IRangedAttackMob attacker, double speed, int minAttackTime, int maxAttackTime, float maxAttackDistance) {
        if (!(attacker instanceof EntityLivingBase)) throw new IllegalArgumentException("ArrowAttackGoal requires Mob implements RangedAttackMob");
        this.rangedAttackEntityHost = attacker;
        this.entityHost = (EntityLiving) attacker;
        this.entityMoveSpeed = speed;
        this.attackIntervalMin = minAttackTime;
        this.maxRangedAttackTime = maxAttackTime;
        this.attackRadius = maxAttackDistance;
        this.maxAttackDistance = maxAttackDistance * maxAttackDistance;
        setMutexBits(3);
    }

    @Override
    public boolean shouldExecute() {
        EntityLivingBase target = entityHost.getAttackTarget();
        if (target == null) return false;
        attackTarget = target;
        return true;
    }

    @Override
    public boolean shouldContinueExecuting() {
        return shouldExecute() || !entityHost.getNavigator().noPath();
    }

    @Override
    public void resetTask() {
        attackTarget = null;
        seeTime = 0;
        rangedAttackTime = -1;
    }

    @Override
    public void updateTask() {
        EntityLivingBase target = attackTarget;
        double distance = entityHost.getDistanceSq(target.mcc$x(), target.getEntityBoundingBox().minY, target.mcc$z());
        boolean sees = entityHost.getEntitySenses().canSee(target);
        seeTime = sees ? seeTime + 1 : 0;
        if (distance <= maxAttackDistance && seeTime >= 20) entityHost.getNavigator().clearPath();
        else entityHost.getNavigator().tryMoveToEntityLiving(target, entityMoveSpeed);
        entityHost.getLookHelper().setLookPositionWithEntity(target, 30.0F, 30.0F);
        float part = MathHelper.sqrt(distance) / attackRadius;
        if (--rangedAttackTime == 0) {
            if (!sees) return;
            rangedAttackEntityHost.attackEntityWithRangedAttack(target, MathHelper.clamp(part, 0.1F, 1.0F));
        } else if (rangedAttackTime > 0) {
            return;
        }
        rangedAttackTime = MathHelper.floor(part * (maxRangedAttackTime - attackIntervalMin) + attackIntervalMin);
    }
}
