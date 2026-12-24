package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.util.MathHelper;
import legacyconnector.v1_7_10.net.minecraft.village.VillageDoorInfo;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** Who is behind the door of a village house at night leaves it closed until morning. */
public class EntityAIRestrictOpenDoor extends EntityAIBase {
    private final EntityCreature entityObj;
    private VillageDoorInfo frontDoor;

    /** 1.5.2 form: the owner is an EntityLiving, speeds are floats. */
    public EntityAIRestrictOpenDoor(legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving e) {
        this(mcc$creature(e));
    }

    public EntityAIRestrictOpenDoor(EntityCreature entity) {
        this.entityObj = entity;
    }

    @Override
    public boolean shouldExecute() {
        World world = entityObj == null ? null : Entity.mcc$get$worldObj(entityObj);
        if (world == null || world.isDaytime()) return false;
        int x = MathHelper.floor_double(Entity.mcc$get$posX(entityObj)), y = MathHelper.floor_double(Entity.mcc$get$posY(entityObj)),
                z = MathHelper.floor_double(Entity.mcc$get$posZ(entityObj));
        var village = World.mcc$get$villageCollectionObj(world).findNearestVillage(x, y, z, 16);
        if (village == null) return false;
        frontDoor = village.findNearestDoor(x, y, z);
        return frontDoor != null && frontDoor.getInsideDistanceSquare(x, y, z) < 2.25D;
    }

    @Override
    public boolean continueExecuting() {
        return !Entity.mcc$get$worldObj(entityObj).isDaytime() && !frontDoor.isDetachedFromVillageFlag
                && frontDoor.isInside(MathHelper.floor_double(Entity.mcc$get$posX(entityObj)), MathHelper.floor_double(Entity.mcc$get$posZ(entityObj)));
    }

    @Override
    public void startExecuting() {
        entityObj.getNavigator().setBreakDoors(false);
        entityObj.getNavigator().setEnterDoors(false);
    }

    @Override
    public void resetTask() {
        entityObj.getNavigator().setBreakDoors(true);
        entityObj.getNavigator().setEnterDoors(true);
        frontDoor = null;
    }

    @Override
    public void updateTask() {
        frontDoor.incrementDoorOpeningRestrictionCounter();
    }
}
