package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityTameable;

/** Tamed: stay put while ordered to sit. */
public class EntityAISit extends EntityAIBase {
    public EntityTameable theEntity;
    private boolean isSitting;

    public EntityAISit(EntityTameable entity) {
        this.theEntity = entity;
        setMutexBits(5);
    }

    @Override
    public boolean shouldExecute() {
        if (!theEntity.isTamed() || theEntity.isInWater() || !theEntity.mcc$get$onGround(theEntity)) return false;
        EntityLivingBase owner = theEntity.getOwner();
        if (owner == null) return true;
        // it stands up beside an owner somebody attacks; otherwise as it was told
        return (theEntity.getDistanceSqToEntity(owner) >= 144.0D || owner.getAITarget() == null) && isSitting;
    }

    @Override
    public void startExecuting() {
        theEntity.getNavigator().clearPathEntity();
        theEntity.setSitting(true);
    }

    @Override
    public void resetTask() {
        theEntity.setSitting(false);
    }

    public void setSitting(boolean sitting) {
        this.isSitting = sitting;
        if (!theEntity.mcc$hosted() && theEntity.mcc$entity() != null) theEntity.setSitting(sitting); // a pet of the game runs its own task
    }
}
