package legacyconnector.v1_12_2.net.minecraft.entity.ai;

import legacyconnector.v1_12_2.net.minecraft.block.state.BlockFaceShape;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityTameable;
import legacyconnector.v1_12_2.net.minecraft.pathfinding.PathNodeType;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** Follows the owner, teleporting next to it when it gets too far away. */
public class EntityAIFollowOwner extends EntityAIBase {
    private final EntityTameable tameable;
    private EntityLivingBase owner;
    private final double followSpeed;
    private int timeToRecalcPath;
    float maxDist;
    float minDist;
    private float oldWaterCost;

    public EntityAIFollowOwner(EntityTameable tameable, double followSpeed, float minDist, float maxDist) {
        this.tameable = tameable;
        this.followSpeed = followSpeed;
        this.minDist = minDist;
        this.maxDist = maxDist;
        setMutexBits(3);
    }

    @Override
    public boolean shouldExecute() {
        EntityLivingBase o = tameable.getOwner();
        if (o == null) return false;
        if (o instanceof legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer p && p.isSpectator()) return false;
        if (tameable.isSitting()) return false;
        if (tameable.getDistanceSq(o) < minDist * minDist) return false;
        owner = o;
        return true;
    }

    @Override
    public boolean shouldContinueExecuting() {
        return !tameable.getNavigator().noPath() && tameable.getDistanceSq(owner) > maxDist * maxDist && !tameable.isSitting();
    }

    @Override
    public void startExecuting() {
        timeToRecalcPath = 0;
        oldWaterCost = tameable.getPathPriority(PathNodeType.WATER);
        tameable.setPathPriority(PathNodeType.WATER, 0.0F);
    }

    @Override
    public void resetTask() {
        owner = null;
        tameable.getNavigator().clearPath();
        tameable.setPathPriority(PathNodeType.WATER, oldWaterCost);
    }

    @Override
    public void updateTask() {
        tameable.getLookHelper().setLookPositionWithEntity(owner, 10.0F, tameable.getVerticalFaceSpeed());
        if (tameable.isSitting() || --timeToRecalcPath > 0) return;
        timeToRecalcPath = 10;
        if (tameable.getNavigator().tryMoveToEntityLiving(owner, followSpeed)) return;
        if (tameable.getLeashed() || tameable.isRiding() || tameable.getDistanceSq(owner) < 144.0D) return;
        int x = MathHelper.floor(Entity.mcc$get$posX(owner)) - 2;
        int z = MathHelper.floor(Entity.mcc$get$posZ(owner)) - 2;
        int y = MathHelper.floor(owner.getEntityBoundingBox().minY);
        for (int dx = 0; dx <= 4; ++dx) {
            for (int dz = 0; dz <= 4; ++dz) {
                if (dx >= 1 && dz >= 1 && dx <= 3 && dz <= 3 || !isTeleportFriendlyBlock(x, z, y, dx, dz)) continue;
                tameable.setLocationAndAngles(x + dx + 0.5F, y, z + dz + 0.5F, Entity.mcc$get$rotationYaw(tameable), Entity.mcc$get$rotationPitch(tameable));
                tameable.getNavigator().clearPath();
                return;
            }
        }
    }

    /** Whether the pet may appear beside its owner here: ground it can stand on with two blocks of air. Mods' pets have their own ground. */
    protected boolean isTeleportFriendlyBlock(int x, int z, int y, int xOffset, int zOffset) {
        World world = Entity.mcc$get$world(tameable);
        BlockPos ground = new BlockPos(x + xOffset, y - 1, z + zOffset);
        IBlockState state = world.getBlockState(ground);
        return state.getBlockFaceShape(world, ground, EnumFacing.DOWN) == BlockFaceShape.SOLID && state.canEntitySpawn(tameable)
                && world.isAirBlock(ground.up()) && world.isAirBlock(ground.up(2));
    }
}
