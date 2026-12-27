package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_7_10.net.minecraft.util.MathHelper;
import legacyconnector.v1_7_10.net.minecraft.util.Vec3;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** Burning under the open sky by day: runs for the shade, also with a target or a helmet. */
public class EntityAIFleeSun extends GoalTask {
    private final EntityCreature theCreature;
    private double shelterX;
    private double shelterY;
    private double shelterZ;
    private final double movementSpeed;
    private final boolean mcc$absolute;

    /** 1.5.2 form: the owner is an EntityLiving, speeds are floats. */
    public EntityAIFleeSun(EntityLiving e, float speed) {
        this(mcc$creature(e), speed);
    }

    public EntityAIFleeSun(EntityCreature entity, float speed) {
        this(entity, speed, true);
    }

    public EntityAIFleeSun(EntityCreature entity, double speed) {
        this(entity, speed, false);
    }

    private EntityAIFleeSun(EntityCreature entity, double speed, boolean absolute) {
        super(entity, 1);
        this.theCreature = entity;
        this.movementSpeed = speed;
        this.mcc$absolute = absolute;
    }

    @Override
    public boolean shouldExecute() {
        World world = theCreature == null ? null : theCreature.mcc$world();
        if (world == null || !world.isDaytime() || !theCreature.isBurning()) return false;
        if (!world.canBlockSeeTheSky(MathHelper.floor_double(theCreature.mcc$x()), (int) Entity.mcc$get$boundingBox(theCreature).minY,
                MathHelper.floor_double(theCreature.mcc$z()))) return false;
        Vec3 shelter = findPossibleShelter(world);
        if (shelter == null) return false;
        shelterX = shelter.xCoord;
        shelterY = shelter.yCoord;
        shelterZ = shelter.zCoord;
        return true;
    }

    @Override
    public boolean continueExecuting() {
        return !theCreature.getNavigator().noPath();
    }

    @Override
    public void startExecuting() {
        theCreature.getNavigator().tryMoveToXYZ(shelterX, shelterY, shelterZ, mcc$pace(movementSpeed, mcc$absolute));
    }

    private Vec3 findPossibleShelter(World world) {
        Random random = theCreature.getRNG();
        double feet = Entity.mcc$get$boundingBox(theCreature).minY;
        for (int i = 0; i < 10; i++) {
            int x = MathHelper.floor_double(theCreature.mcc$x() + random.nextInt(20) - 10.0D);
            int y = MathHelper.floor_double(feet + random.nextInt(6) - 3.0D);
            int z = MathHelper.floor_double(theCreature.mcc$z() + random.nextInt(20) - 10.0D);
            if (!world.canBlockSeeTheSky(x, y, z) && theCreature.getBlockPathWeight(x, y, z) < 0.0F) return Vec3.createVectorHelper(x, y, z);
        }
        return null;
    }
}
