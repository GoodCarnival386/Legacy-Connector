package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityTameable;
import legacyconnector.v1_7_10.net.minecraft.util.MathHelper;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** Tamed: walk to the owner when further than {@code minDist}; teleport next to them when far away. */
public class EntityAIFollowOwner extends GoalTask {
    private final EntityTameable thePet;
    private EntityLivingBase theOwner;
    private final double speed;
    private final float minDist;
    private final float maxDist;
    private int timeToRecalcPath;
    private boolean field_75344_i;
    private boolean mcc$absolute;

    /** 1.5.2 form: the owner is an EntityLiving, speeds are floats. */
    public EntityAIFollowOwner(legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityTameable pet, float speed, float min, float max) {
        this(pet, (double) speed, min, max);
        this.mcc$absolute = true;
    }

    public EntityAIFollowOwner(EntityTameable pet, double speed, float minDist, float maxDist) {
        super(pet, 3);
        this.thePet = pet;
        this.speed = speed;
        this.minDist = minDist;
        this.maxDist = maxDist;
    }

    @Override
    public boolean shouldExecute() {
        EntityLivingBase owner = thePet.getOwner();
        if (owner == null || thePet.isSitting() || thePet.getDistanceSqToEntity(owner) < minDist * minDist) return false;
        theOwner = owner;
        return true;
    }

    @Override
    public boolean continueExecuting() {
        return !thePet.getNavigator().noPath() && thePet.getDistanceSqToEntity(theOwner) > maxDist * maxDist && !thePet.isSitting();
    }

    @Override
    public void startExecuting() {
        timeToRecalcPath = 0;
        field_75344_i = thePet.getNavigator().getAvoidsWater();
        thePet.getNavigator().setAvoidsWater(false);
    }

    @Override
    public void resetTask() {
        theOwner = null;
        thePet.getNavigator().clearPathEntity();
        thePet.getNavigator().setAvoidsWater(field_75344_i);
    }

    @Override
    public void updateTask() {
        thePet.getLookHelper().setLookPositionWithEntity(theOwner, 10.0F, thePet.getVerticalFaceSpeed());
        if (thePet.isSitting() || --timeToRecalcPath > 0) return;
        timeToRecalcPath = 10;
        if (thePet.getNavigator().tryMoveToEntityLiving(theOwner, mcc$pace(speed, mcc$absolute))) return;
        if (thePet.getLeashed() || thePet.getDistanceSqToEntity(theOwner) < 144.0D) return;
        World world = thePet.mcc$world();
        int x = MathHelper.floor_double(theOwner.mcc$x()) - 2;
        int z = MathHelper.floor_double(theOwner.mcc$z()) - 2;
        int y = MathHelper.floor_double(Entity.mcc$get$boundingBox(theOwner).minY);
        for (int dx = 0; dx <= 4; dx++) {
            for (int dz = 0; dz <= 4; dz++) {
                if (dx >= 1 && dz >= 1 && dx <= 3 && dz <= 3) continue;
                // on anything with a solid top, into anything that is no full block (grass, snow, water)
                if (!World.doesBlockHaveSolidTopSurface(world, x + dx, y - 1, z + dz) || world.getBlock(x + dx, y, z + dz).isNormalCube()
                        || world.getBlock(x + dx, y + 1, z + dz).isNormalCube()) continue;
                thePet.setLocationAndAngles(x + dx + 0.5F, y, z + dz + 0.5F, Entity.mcc$get$rotationYaw(thePet), Entity.mcc$get$rotationPitch(thePet));
                thePet.getNavigator().clearPathEntity();
                return;
            }
        }
    }
}
