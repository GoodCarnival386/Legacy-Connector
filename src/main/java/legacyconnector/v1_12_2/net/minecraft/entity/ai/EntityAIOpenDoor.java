package legacyconnector.v1_12_2.net.minecraft.entity.ai;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLiving;

/** Opens a wooden door in the way and, if asked to, closes it a second later or when the mob is through. */
public class EntityAIOpenDoor extends EntityAIDoorInteract {
    boolean closeDoor;
    int closeDoorTemporisation;

    public EntityAIOpenDoor(EntityLiving entity, boolean closeDoor) {
        super(entity);
        this.closeDoor = closeDoor;
    }

    @Override
    public boolean shouldContinueExecuting() {
        return closeDoor && closeDoorTemporisation > 0 && super.shouldContinueExecuting();
    }

    @Override
    public void startExecuting() {
        closeDoorTemporisation = 20;
        doorBlock.toggleDoor(Entity.mcc$get$world(entity), doorPosition, true);
    }

    @Override
    public void resetTask() {
        if (closeDoor) doorBlock.toggleDoor(Entity.mcc$get$world(entity), doorPosition, false);
    }

    @Override
    public void updateTask() {
        --closeDoorTemporisation;
        super.updateTask();
    }
}
