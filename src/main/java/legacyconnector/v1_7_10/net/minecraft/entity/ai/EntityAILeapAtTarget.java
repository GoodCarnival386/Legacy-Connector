package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.util.MathHelper;

/** Leaps at the attack target from two to four blocks away, one time in five (the modern goal: one in three). */
public class EntityAILeapAtTarget extends GoalTask {
    EntityLiving leaper;
    EntityLivingBase leapTarget;
    float leapMotionY;

    public EntityAILeapAtTarget(EntityLiving entity, float leapMotionY) {
        super(entity, 5);
        this.leaper = entity;
        this.leapMotionY = leapMotionY;
    }

    @Override
    public boolean shouldExecute() {
        leapTarget = leaper == null ? null : leaper.getAttackTarget();
        if (leapTarget == null) return false;
        double distance = leaper.getDistanceSqToEntity(leapTarget);
        return distance >= 4.0D && distance <= 16.0D && Entity.mcc$get$onGround(leaper) && leaper.getRNG().nextInt(5) == 0;
    }

    @Override
    public boolean continueExecuting() {
        return !Entity.mcc$get$onGround(leaper);
    }

    @Override
    public void startExecuting() {
        double dx = leapTarget.mcc$x() - leaper.mcc$x();
        double dz = leapTarget.mcc$z() - leaper.mcc$z();
        float length = MathHelper.sqrt_double(dx * dx + dz * dz);
        Entity.mcc$set$motionX(leaper, Entity.mcc$get$motionX(leaper) + dx / length * 0.5D * 0.800000011920929D + Entity.mcc$get$motionX(leaper) * 0.20000000298023224D);
        Entity.mcc$set$motionZ(leaper, Entity.mcc$get$motionZ(leaper) + dz / length * 0.5D * 0.800000011920929D + Entity.mcc$get$motionZ(leaper) * 0.20000000298023224D);
        Entity.mcc$set$motionY(leaper, leapMotionY);
    }
}
