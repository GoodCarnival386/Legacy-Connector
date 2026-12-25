package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityTameable;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.pathfinding.PathEntity;
import legacyconnector.v1_7_10.net.minecraft.util.Vec3;

/**
 * Runs from the closest player, or from an entity of another class it sees. Written out as 1.7.10 had it: a tamed animal does not run from players, and a
 * player is run from unseen and in creative mode too, where the modern goal looks for someone it could fight.
 */
public class EntityAIAvoidEntity extends GoalTask {
    private final EntityCreature theEntity;
    private final double farSpeed;
    private final double nearSpeed;
    private final boolean mcc$absolute;
    private Entity closestLivingEntity;
    private final float distanceFromEntity;
    private PathEntity entityPathEntity;
    private final Class<?> targetEntityClass;

    /** 1.5.2 form: the owner is an EntityLiving, speeds are floats. */
    public EntityAIAvoidEntity(EntityLiving e, Class<?> cls, float dist, float far, float near) {
        this(mcc$creature(e), cls, dist, far, near);
    }

    /** 1.5.2 / 1.4.7 form with an EntityCreature owner: the speeds are absolute floats (see {@link GoalTask#mcc$multiplier}). */
    public EntityAIAvoidEntity(EntityCreature entity, Class<?> avoidClass, float distance, float farSpeed, float nearSpeed) {
        this(entity, avoidClass, distance, farSpeed, nearSpeed, true);
    }

    public EntityAIAvoidEntity(EntityCreature entity, Class<?> avoidClass, float distance, double farSpeed, double nearSpeed) {
        this(entity, avoidClass, distance, farSpeed, nearSpeed, false);
    }

    private EntityAIAvoidEntity(EntityCreature entity, Class<?> avoidClass, float distance, double farSpeed, double nearSpeed, boolean absolute) {
        super(entity, 1);
        this.theEntity = entity;
        this.targetEntityClass = avoidClass;
        this.distanceFromEntity = distance;
        this.farSpeed = farSpeed;
        this.nearSpeed = nearSpeed;
        this.mcc$absolute = absolute;
    }

    @Override
    public boolean shouldExecute() {
        if (theEntity == null) return false;
        if (targetEntityClass == EntityPlayer.class) {
            if (theEntity instanceof EntityTameable tameable && tameable.isTamed()) return false;
            closestLivingEntity = theEntity.mcc$world().getClosestPlayerToEntity(theEntity, distanceFromEntity);
            if (closestLivingEntity == null) return false;
        } else {
            List<?> near = theEntity.mcc$world().selectEntitiesWithinAABB(targetEntityClass,
                    Entity.mcc$get$boundingBox(theEntity).expand(distanceFromEntity, 3.0D, distanceFromEntity),
                    e -> e.isEntityAlive() && theEntity.getEntitySenses().canSee(e));
            if (near.isEmpty()) return false;
            closestLivingEntity = (Entity) near.get(0);
        }
        Vec3 away = RandomPositionGenerator.findRandomTargetBlockAwayFrom(theEntity, 16, 7,
                Vec3.createVectorHelper(closestLivingEntity.mcc$x(), closestLivingEntity.mcc$y(), closestLivingEntity.mcc$z()));
        if (away == null) return false;
        if (closestLivingEntity.getDistanceSq(away.xCoord, away.yCoord, away.zCoord) < closestLivingEntity.getDistanceSqToEntity(theEntity)) return false;
        entityPathEntity = theEntity.getNavigator().getPathToXYZ(away.xCoord, away.yCoord, away.zCoord);
        return entityPathEntity != null && entityPathEntity.isDestinationSame(away);
    }

    @Override
    public boolean continueExecuting() {
        return !theEntity.getNavigator().noPath();
    }

    @Override
    public void startExecuting() {
        theEntity.getNavigator().setPath(entityPathEntity, mcc$pace(farSpeed, mcc$absolute));
    }

    @Override
    public void resetTask() {
        closestLivingEntity = null;
    }

    @Override
    public void updateTask() {
        boolean near = theEntity.getDistanceSqToEntity(closestLivingEntity) < 49.0D;
        theEntity.getNavigator().setSpeed(mcc$pace(near ? nearSpeed : farSpeed, mcc$absolute));
    }
}
