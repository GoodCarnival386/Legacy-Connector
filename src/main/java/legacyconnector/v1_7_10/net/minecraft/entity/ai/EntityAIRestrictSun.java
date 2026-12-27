package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;

/** By day the mob's ways keep to the shade; a helmet changes nothing (that came with 1.9). */
public class EntityAIRestrictSun extends GoalTask {
    private final EntityCreature theEntity;

    /** 1.5.2 form: the owner is an EntityLiving. */
    public EntityAIRestrictSun(EntityLiving e) {
        this(mcc$creature(e));
    }

    public EntityAIRestrictSun(EntityCreature entity) {
        super(entity, 0);
        this.theEntity = entity;
    }

    @Override
    public boolean shouldExecute() {
        return theEntity != null && theEntity.mcc$world().isDaytime();
    }

    @Override
    public boolean continueExecuting() {
        return shouldExecute();
    }

    @Override
    public void startExecuting() {
        theEntity.getNavigator().setAvoidSun(true);
    }

    @Override
    public void resetTask() {
        theEntity.getNavigator().setAvoidSun(false);
    }
}
