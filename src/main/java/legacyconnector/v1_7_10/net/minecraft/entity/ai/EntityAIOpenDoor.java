package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;

/** Opens a wooden door in the way and, if asked to, closes it a second later or when the mob is through. */
public class EntityAIOpenDoor extends EntityAIDoorInteract {
    boolean closeDoor;
    int closeDoorTemporisation;

    public EntityAIOpenDoor(EntityLiving entity, boolean closeDoor) {
        super(entity);
        this.closeDoor = closeDoor;
    }

    @Override
    public boolean continueExecuting() {
        return closeDoor && closeDoorTemporisation > 0 && super.continueExecuting();
    }

    @Override
    public void startExecuting() {
        closeDoorTemporisation = 20;
        mcc$open(true);
    }

    @Override
    public void resetTask() {
        if (closeDoor) mcc$open(false);
    }

    private void mcc$open(boolean open) {
        doorBlock.func_150014_a(Entity.mcc$get$worldObj(theEntity), entityPosX, entityPosY, entityPosZ, open);
    }

    @Override
    public void updateTask() {
        --closeDoorTemporisation;
        super.updateTask();
    }
}
