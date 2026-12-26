package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;

/**
 * Looks at the attack target or the closest entity of a class for two to four seconds. Written out as 1.7.10 had it: distance alone decides, where the
 * modern goal wants a clear line of sight (a mob inside its own block's box never turned to the player) and looks half as long.
 */
public class EntityAIWatchClosest extends GoalTask {
    private final EntityLiving theWatcher;
    protected Entity closestEntity;
    private final float maxDistanceForPlayer;
    private int lookTime;
    private final float field_75331_e;
    private final Class<?> watchedClass;

    public EntityAIWatchClosest(EntityLiving entity, Class<?> watchTarget, float distance) {
        this(entity, watchTarget, distance, 0.02F);
    }

    public EntityAIWatchClosest(EntityLiving entity, Class<?> watchTarget, float distance, float chance) {
        super(entity, 2);
        this.theWatcher = entity;
        this.watchedClass = watchTarget;
        this.maxDistanceForPlayer = distance;
        this.field_75331_e = chance;
    }

    @Override
    public boolean shouldExecute() {
        if (theWatcher.getRNG().nextFloat() >= field_75331_e) return false;
        if (theWatcher.getAttackTarget() != null) closestEntity = theWatcher.getAttackTarget();
        if (watchedClass == EntityPlayer.class) {
            closestEntity = theWatcher.mcc$world().getClosestPlayerToEntity(theWatcher, maxDistanceForPlayer);
        } else {
            closestEntity = theWatcher.mcc$world().findNearestEntityWithinAABB(watchedClass,
                    Entity.mcc$get$boundingBox(theWatcher).expand(maxDistanceForPlayer, 3.0D, maxDistanceForPlayer), theWatcher);
        }
        return closestEntity != null;
    }

    @Override
    public boolean continueExecuting() {
        return closestEntity.isEntityAlive() && theWatcher.getDistanceSqToEntity(closestEntity) <= maxDistanceForPlayer * maxDistanceForPlayer && lookTime > 0;
    }

    @Override
    public void startExecuting() {
        lookTime = 40 + theWatcher.getRNG().nextInt(40);
    }

    @Override
    public void resetTask() {
        closestEntity = null;
    }

    @Override
    public void updateTask() {
        theWatcher.getLookHelper().setLookPosition(closestEntity.mcc$x(), closestEntity.mcc$y() + closestEntity.getEyeHeight(), closestEntity.mcc$z(), 10.0F,
                theWatcher.getVerticalFaceSpeed());
        --lookTime;
    }
}
