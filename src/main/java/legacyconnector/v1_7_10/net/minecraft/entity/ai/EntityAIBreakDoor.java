package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.EntityLiving;
import legacyconnector.v1_7_10.net.minecraft.world.EnumDifficulty;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** Hammers for twelve seconds at a wooden door in the way, on every difficulty; only on hard the door gives in. */
public class EntityAIBreakDoor extends EntityAIDoorInteract {
    private int breakingTime;
    private int field_75358_j = -1;

    public EntityAIBreakDoor(EntityLiving entity) {
        super(entity);
    }

    private World mcc$level() {
        return Entity.mcc$get$worldObj(theEntity);
    }

    @Override
    public boolean shouldExecute() {
        return super.shouldExecute() && mcc$level().getGameRules().getGameRuleBooleanValue("mobGriefing")
                && !doorBlock.func_150015_f(mcc$level(), entityPosX, entityPosY, entityPosZ);
    }

    @Override
    public void startExecuting() {
        super.startExecuting();
        breakingTime = 0;
    }

    @Override
    public boolean continueExecuting() {
        double distance = theEntity.getDistanceSq(entityPosX, entityPosY, entityPosZ);
        return breakingTime <= 240 && !doorBlock.func_150015_f(mcc$level(), entityPosX, entityPosY, entityPosZ) && distance < 4.0D;
    }

    @Override
    public void resetTask() {
        super.resetTask();
        mcc$level().destroyBlockInWorldPartially(theEntity.getEntityId(), entityPosX, entityPosY, entityPosZ, -1);
    }

    @Override
    public void updateTask() {
        super.updateTask();
        World world = mcc$level();
        if (theEntity.getRNG().nextInt(20) == 0) world.playAuxSFX(1010, entityPosX, entityPosY, entityPosZ, 0);
        ++breakingTime;
        int progress = (int) (breakingTime / 240.0F * 10.0F);
        if (progress != field_75358_j) {
            world.destroyBlockInWorldPartially(theEntity.getEntityId(), entityPosX, entityPosY, entityPosZ, progress);
            field_75358_j = progress;
        }
        if (breakingTime == 240 && World.mcc$get$difficultySetting(world) == EnumDifficulty.HARD) {
            world.setBlockToAir(entityPosX, entityPosY, entityPosZ);
            world.playAuxSFX(1012, entityPosX, entityPosY, entityPosZ, 0);
            world.playAuxSFX(2001, entityPosX, entityPosY, entityPosZ, Block.getIdFromBlock(doorBlock));
        }
    }
}
