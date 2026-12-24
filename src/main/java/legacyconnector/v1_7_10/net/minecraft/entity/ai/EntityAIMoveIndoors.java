package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.util.MathHelper;
import legacyconnector.v1_7_10.net.minecraft.util.Vec3;
import legacyconnector.v1_7_10.net.minecraft.village.VillageDoorInfo;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** At night, in the rain and (1.7) where it never storms, now and then: go behind the door of a village house. */
public class EntityAIMoveIndoors extends EntityAIBase {
    private final EntityCreature entityObj;
    private VillageDoorInfo doorInfo;
    private int insidePosX = -1;
    private int insidePosZ = -1;

    /** 1.5.2 form: the owner is an EntityLiving, speeds are floats. */
    public EntityAIMoveIndoors(legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving e) {
        this(mcc$creature(e));
    }

    public EntityAIMoveIndoors(EntityCreature entity) {
        this.entityObj = entity;
        setMutexBits(1);
    }

    @Override
    public boolean shouldExecute() {
        World world = entityObj == null ? null : Entity.mcc$get$worldObj(entityObj);
        if (world == null) return false;
        double posY = Entity.mcc$get$posY(entityObj);
        int x = MathHelper.floor_double(Entity.mcc$get$posX(entityObj)), y = MathHelper.floor_double(posY), z = MathHelper.floor_double(Entity.mcc$get$posZ(entityObj));
        if (world.isDaytime() && !world.isRaining()
                && (legacyconnector.v1_6_4.net.minecraft.util.Ids.idEraClass(entityObj.getClass()) || world.getBiomeGenForCoords(x, z).canSpawnLightningBolt())) return false;
        if (World.mcc$get$provider(world).hasNoSky || entityObj.getRNG().nextInt(50) != 0) return false;
        if (insidePosX != -1 && entityObj.getDistanceSq(insidePosX, posY, insidePosZ) < 4.0D) return false;
        var village = World.mcc$get$villageCollectionObj(world).findNearestVillage(x, y, z, 14);
        if (village == null) return false;
        doorInfo = village.findNearestDoorUnrestricted(x, y, z);
        return doorInfo != null;
    }

    @Override
    public boolean continueExecuting() {
        return !entityObj.getNavigator().noPath();
    }

    @Override
    public void startExecuting() {
        insidePosX = -1;
        double x = doorInfo.getInsidePosX(), z = doorInfo.getInsidePosZ();
        if (entityObj.getDistanceSq(x, doorInfo.posY, z) > 256.0D) {
            Vec3 spot = RandomPositionGenerator.findRandomTargetBlockTowards(entityObj, 14, 3, Vec3.createVectorHelper(x + 0.5D, doorInfo.getInsidePosY(), z + 0.5D));
            if (spot != null) entityObj.getNavigator().tryMoveToXYZ(spot.xCoord, spot.yCoord, spot.zCoord, 1.0D);
        } else {
            entityObj.getNavigator().tryMoveToXYZ(x + 0.5D, doorInfo.getInsidePosY(), z + 0.5D, 1.0D);
        }
    }

    @Override
    public void resetTask() {
        insidePosX = doorInfo.getInsidePosX();
        insidePosZ = doorInfo.getInsidePosZ();
        doorInfo = null;
    }
}
