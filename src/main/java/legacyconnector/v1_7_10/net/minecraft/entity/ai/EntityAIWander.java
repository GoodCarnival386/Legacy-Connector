package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_7_10.net.minecraft.util.Vec3;

/** Walks to a random spot, on average every 120th time it is asked (the modern goal counts on being asked half as often). */
public class EntityAIWander extends GoalTask {
    private final EntityCreature entity;
    private double xPosition;
    private double yPosition;
    private double zPosition;
    private final double speed;
    private final boolean mcc$absolute;

    /** 1.5.2 form: the owner is an EntityLiving, speeds are floats. */
    public EntityAIWander(EntityLiving e, float speed) {
        this(mcc$creature(e), speed);
    }

    /** 1.5.2 / 1.4.7 form with an EntityCreature owner: the float is the absolute speed (see {@link GoalTask#mcc$multiplier}). */
    public EntityAIWander(EntityCreature entity, float speed) {
        this(entity, speed, true);
    }

    public EntityAIWander(EntityCreature entity, double speed) {
        this(entity, speed, false);
    }

    private EntityAIWander(EntityCreature entity, double speed, boolean absolute) {
        super(entity, 1);
        this.entity = entity;
        this.speed = speed;
        this.mcc$absolute = absolute;
    }

    @Override
    public boolean shouldExecute() {
        if (entity == null || entity.getAge() >= 100 || entity.getRNG().nextInt(120) != 0) return false;
        Vec3 to = RandomPositionGenerator.findRandomTarget(entity, 10, 7);
        if (to == null) return false;
        xPosition = to.xCoord;
        yPosition = to.yCoord;
        zPosition = to.zCoord;
        return true;
    }

    @Override
    public boolean continueExecuting() {
        return !entity.getNavigator().noPath();
    }

    @Override
    public void startExecuting() {
        entity.getNavigator().tryMoveToXYZ(xPosition, yPosition, zPosition, mcc$pace(speed, mcc$absolute));
    }
}
