package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_7_10.net.minecraft.util.Vec3;

/** Runs about while the mob remembers who hurt it or burns (the modern goal goes by kinds of damage and looks for water). */
public class EntityAIPanic extends GoalTask {
    private final EntityCreature theEntityCreature;
    private final double speed;
    private final boolean mcc$absolute;
    private double randPosX;
    private double randPosY;
    private double randPosZ;

    /** 1.5.2 form: the owner is an EntityLiving, speeds are floats. */
    public EntityAIPanic(EntityLiving e, float speed) {
        this(mcc$creature(e), speed);
    }

    /** 1.5.2 / 1.4.7 form with an EntityCreature owner: the float is the absolute speed (see {@link GoalTask#mcc$multiplier}). */
    public EntityAIPanic(EntityCreature entity, float speed) {
        this(entity, speed, true);
    }

    public EntityAIPanic(EntityCreature entity, double speed) {
        this(entity, speed, false);
    }

    private EntityAIPanic(EntityCreature entity, double speed, boolean absolute) {
        super(entity, 1);
        this.theEntityCreature = entity;
        this.speed = speed;
        this.mcc$absolute = absolute;
    }

    @Override
    public boolean shouldExecute() {
        if (theEntityCreature == null || theEntityCreature.getAITarget() == null && !theEntityCreature.isBurning()) return false;
        Vec3 to = RandomPositionGenerator.findRandomTarget(theEntityCreature, 5, 4);
        if (to == null) return false;
        randPosX = to.xCoord;
        randPosY = to.yCoord;
        randPosZ = to.zCoord;
        return true;
    }

    @Override
    public void startExecuting() {
        theEntityCreature.getNavigator().tryMoveToXYZ(randPosX, randPosY, randPosZ, mcc$pace(speed, mcc$absolute));
    }

    @Override
    public boolean continueExecuting() {
        return !theEntityCreature.getNavigator().noPath();
    }
}
