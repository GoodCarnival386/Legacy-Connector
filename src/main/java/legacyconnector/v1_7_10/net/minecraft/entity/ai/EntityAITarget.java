package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.IEntityOwnable;
import legacyconnector.v1_7_10.net.minecraft.entity.SharedMonsterAttributes;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;

/** Base of legacy targeting tasks: keeps the attack target while it stays valid, visible and in follow range. */
public abstract class EntityAITarget extends EntityAIBase {
    protected EntityCreature taskOwner;
    protected boolean shouldCheckSight;
    private final boolean nearbyOnly;
    private int unseenTicks;
    /** Whether the target can be walked to: 0 not looked at yet, 1 yes, 2 no; looked at again when the delay is over. */
    private int targetSearchStatus;
    private int targetSearchDelay;
    /** The follow distance 1.5.2 tasks pass to their constructor (0 = use the follow range attribute). */
    protected float targetDistance;

    /** 1.5.2 form: the owner is an EntityLiving, speeds are floats. */
    /** 1.5.2 form: the owner is an EntityLiving, speeds are floats. */
    public EntityAITarget(legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving e, float distance, boolean sight, boolean nearby) {
        this(mcc$creature(e), sight, nearby);
        this.targetDistance = distance;
    }

    public EntityAITarget(legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving e, float distance, boolean sight) {
        this(mcc$creature(e), sight, false);
        this.targetDistance = distance;
    }

    public EntityAITarget(EntityCreature owner, boolean checkSight) {
        this(owner, checkSight, false);
    }

    public EntityAITarget(EntityCreature owner, boolean checkSight, boolean nearbyOnly) {
        this.taskOwner = owner;
        this.shouldCheckSight = checkSight;
        this.nearbyOnly = nearbyOnly;
    }

    @Override
    public boolean continueExecuting() {
        EntityLivingBase target = taskOwner.getAttackTarget();
        if (target == null || !target.isEntityAlive()) return false;
        double range = getTargetDistance();
        if (taskOwner.getDistanceSqToEntity(target) > range * range) return false;
        if (shouldCheckSight) {
            if (taskOwner.getEntitySenses().canSee(target)) unseenTicks = 0;
            else if (++unseenTicks > 60) return false;
        }
        // (1.7.10 had no spectators: nobody hunts one)
        return !(target instanceof legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayerMP p && (p.mcc$player().isCreative() || p.mcc$player().isSpectator()));
    }

    protected double getTargetDistance() {
        if (targetDistance > 0) return targetDistance;
        var a = taskOwner.getEntityAttribute(SharedMonsterAttributes.followRange);
        return a == null ? 16.0 : a.getAttributeValue();
    }

    @Override
    public void startExecuting() {
        targetSearchStatus = 0;
        targetSearchDelay = 0;
        unseenTicks = 0;
    }

    @Override
    public void resetTask() {
        taskOwner.setAttackTarget(null);
    }

    protected boolean isSuitableTarget(EntityLivingBase target, boolean ignoreDisabledDamage) {
        if (target == null || target == taskOwner || !target.isEntityAlive()) return false;
        if (!taskOwner.canAttackClass(target.getClass())) return false;
        if (taskOwner instanceof IEntityOwnable owned && owned.func_152113_b() != null && !owned.func_152113_b().isEmpty()) {
            if (target instanceof IEntityOwnable other && owned.func_152113_b().equals(other.func_152113_b())) return false;
            if (target == owned.getOwner()) return false;
        }
        if (target instanceof EntityPlayer p && !ignoreDisabledDamage && legacyconnector.v1_7_10.net.minecraft.entity.player.PlayerCapabilities.mcc$get$disableDamage(p.capabilities)) return false;
        if (!taskOwner.isWithinHomeDistance((int) Math.floor(target.mcc$x()), (int) Math.floor(target.mcc$y()), (int) Math.floor(target.mcc$z()))) return false;
        if (shouldCheckSight && !taskOwner.getEntitySenses().canSee(target)) return false;
        if (nearbyOnly) {
            if (--targetSearchDelay <= 0) targetSearchStatus = 0;
            if (targetSearchStatus == 0) targetSearchStatus = canEasilyReach(target) ? 1 : 2;
            if (targetSearchStatus == 2) return false;
        }
        return true;
    }

    /** Whether the path to the target ends within a block and a half of it. */
    private boolean canEasilyReach(EntityLivingBase target) {
        targetSearchDelay = 10 + taskOwner.getRNG().nextInt(5);
        var path = taskOwner.getNavigator().getPathToEntityLiving(target);
        var end = path == null ? null : path.getFinalPathPoint();
        if (end == null) return false;
        int dx = end.xCoord - (int) Math.floor(target.mcc$x());
        int dz = end.zCoord - (int) Math.floor(target.mcc$z());
        return dx * dx + dz * dz <= 2.25D;
    }
}
