package legacyconnector.v1_12_2.net.minecraft.entity.ai;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;

/** Leaps at the attack target from two to four blocks away, one time in five (the modern goal: one in three). */
public class EntityAILeapAtTarget extends EntityAIBase {
    EntityLiving leaper;
    EntityLivingBase leapTarget;
    float leapMotionY;

    public EntityAILeapAtTarget(EntityLiving entity, float motionY) {
        this.leaper = entity;
        this.leapMotionY = motionY;
        setMutexBits(5);
    }

    @Override
    public boolean shouldExecute() {
        leapTarget = leaper == null ? null : leaper.getAttackTarget();
        if (leapTarget == null) return false;
        double distance = leaper.getDistanceSq(leapTarget);
        return distance >= 4.0D && distance <= 16.0D && Entity.mcc$get$onGround(leaper) && leaper.getRNG().nextInt(5) == 0;
    }

    @Override
    public boolean shouldContinueExecuting() {
        return !Entity.mcc$get$onGround(leaper);
    }

    @Override
    public void startExecuting() {
        double dx = leapTarget.mcc$x() - leaper.mcc$x();
        double dz = leapTarget.mcc$z() - leaper.mcc$z();
        float length = MathHelper.sqrt(dx * dx + dz * dz);
        if (length >= 1.0E-4D) {
            Entity.mcc$set$motionX(leaper, Entity.mcc$get$motionX(leaper) + dx / length * 0.5D * 0.800000011920929D + Entity.mcc$get$motionX(leaper) * 0.20000000298023224D);
            Entity.mcc$set$motionZ(leaper, Entity.mcc$get$motionZ(leaper) + dz / length * 0.5D * 0.800000011920929D + Entity.mcc$get$motionZ(leaper) * 0.20000000298023224D);
        }
        Entity.mcc$set$motionY(leaper, leapMotionY);
    }
}
