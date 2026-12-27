package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.BlockDoor;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;

/**
 * Base of the door tasks (1.7.10 {@code EntityAIDoorInteract}): finds a wooden door on the entity's path that it has run into and stops when the entity
 * has walked past it. Mods subclass it for their own door behaviour (open for allies, break for raiders).
 */
public abstract class EntityAIDoorInteract extends EntityAIBase {
    protected EntityLiving theEntity;
    protected int entityPosX;
    protected int entityPosY;
    protected int entityPosZ;
    protected BlockDoor doorBlock;
    boolean hasStoppedDoorInteraction;
    float entityPositionX;
    float entityPositionZ;

    public EntityAIDoorInteract(EntityLiving entity) {
        this.theEntity = entity;
    }

    @Override
    public boolean shouldExecute() {
        var e = theEntity.mcc$entity;
        if (e == null || !legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$isCollidedHorizontally(theEntity)) return false;
        var navigator = theEntity.getNavigator();
        var path = navigator == null ? null : navigator.getPath();
        if (path == null || path.isFinished() || !navigator.getCanBreakDoors()) return false;
        for (int i = 0; i < Math.min(path.getCurrentPathIndex() + 2, path.getCurrentPathLength()); i++) {
            var point = path.getPathPointFromIndex(i);
            entityPosX = point.xCoord;
            entityPosY = point.yCoord + 1; // the upper half of the door in front of the step
            entityPosZ = point.zCoord;
            if (theEntity.getDistanceSq(entityPosX, theEntity.mcc$y(), entityPosZ) <= 2.25D) {
                doorBlock = getWoodenDoorBlock(entityPosX, entityPosY, entityPosZ);
                if (doorBlock != null) return true;
            }
        }
        entityPosX = (int) Math.floor(theEntity.mcc$x());
        entityPosY = (int) Math.floor(theEntity.mcc$y() + 1.0D);
        entityPosZ = (int) Math.floor(theEntity.mcc$z());
        doorBlock = getWoodenDoorBlock(entityPosX, entityPosY, entityPosZ);
        return doorBlock != null;
    }

    @Override
    public boolean continueExecuting() {
        return !hasStoppedDoorInteraction;
    }

    @Override
    public void startExecuting() {
        hasStoppedDoorInteraction = false;
        entityPositionX = (float) (entityPosX + 0.5F - theEntity.mcc$x());
        entityPositionZ = (float) (entityPosZ + 0.5F - theEntity.mcc$z());
    }

    @Override
    public void updateTask() {
        float dx = (float) (entityPosX + 0.5F - theEntity.mcc$x());
        float dz = (float) (entityPosZ + 0.5F - theEntity.mcc$z());
        if (entityPositionX * dx + entityPositionZ * dz < 0.0F) hasStoppedDoorInteraction = true;
    }

    /** The wooden door at a position, or null (iron doors do not open for a mob). A door of a wood 1.7.10 had no door of counts as the one it had. */
    private BlockDoor getWoodenDoorBlock(int x, int y, int z) {
        var world = legacyconnector.v1_7_10.net.minecraft.entity.Entity.mcc$get$worldObj(theEntity);
        Block block = world.getBlock(x, y, z);
        if (!BlockDoor.mcc$isWoodenDoor(world, block, x, y, z)) return null;
        return legacyconnector.v1_7_10.net.minecraft.init.Blocks.wooden_door instanceof BlockDoor door ? door : null;
    }
}
