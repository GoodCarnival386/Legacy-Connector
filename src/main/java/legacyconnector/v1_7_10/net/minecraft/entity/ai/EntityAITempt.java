package legacyconnector.v1_7_10.net.minecraft.entity.ai;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityCreature;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/** Follows the closest player within ten blocks while that one holds the item; after losing interest it is asked a hundred times before it follows again. */
public class EntityAITempt extends GoalTask {
    private final EntityCreature temptedEntity;
    private final double field_75282_b;
    private double targetX;
    private double targetY;
    private double targetZ;
    private double field_75278_f;
    private double field_75279_g;
    private EntityPlayer temptingPlayer;
    private int delayTemptCounter;
    private boolean isRunning;
    private final Item field_151484_k;
    private final boolean scaredByPlayerMovement;
    private boolean field_75286_m;

    public EntityAITempt(EntityCreature entity, double speed, Item item, boolean scaredByPlayerMovement) {
        super(entity, 3);
        this.temptedEntity = entity;
        this.field_75282_b = speed;
        this.field_151484_k = item;
        this.scaredByPlayerMovement = scaredByPlayerMovement;
    }

    @Override
    public boolean shouldExecute() {
        if (delayTemptCounter > 0) {
            --delayTemptCounter;
            return false;
        }
        temptingPlayer = temptedEntity.mcc$world().getClosestPlayerToEntity(temptedEntity, 10.0D);
        ItemStack held = temptingPlayer == null ? null : temptingPlayer.getCurrentEquippedItem();
        return held != null && held.getItem() == field_151484_k;
    }

    @Override
    public boolean continueExecuting() {
        if (scaredByPlayerMovement) {
            float pitch = EntityPlayer.mcc$get$rotationPitch(temptingPlayer), yaw = EntityPlayer.mcc$get$rotationYaw(temptingPlayer);
            if (temptedEntity.getDistanceSqToEntity(temptingPlayer) < 36.0D) {
                if (temptingPlayer.getDistanceSq(targetX, targetY, targetZ) > 0.010000000000000002D) return false;
                if (Math.abs(pitch - field_75278_f) > 5.0D || Math.abs(yaw - field_75279_g) > 5.0D) return false;
            } else {
                mcc$remember();
            }
            field_75278_f = pitch;
            field_75279_g = yaw;
        }
        return shouldExecute();
    }

    private void mcc$remember() {
        targetX = temptingPlayer.mcc$x();
        targetY = temptingPlayer.mcc$y();
        targetZ = temptingPlayer.mcc$z();
    }

    @Override
    public void startExecuting() {
        mcc$remember();
        isRunning = true;
        field_75286_m = temptedEntity.getNavigator().getAvoidsWater();
        temptedEntity.getNavigator().setAvoidsWater(false);
    }

    @Override
    public void resetTask() {
        temptingPlayer = null;
        temptedEntity.getNavigator().clearPathEntity();
        delayTemptCounter = 100;
        isRunning = false;
        temptedEntity.getNavigator().setAvoidsWater(field_75286_m);
    }

    @Override
    public void updateTask() {
        temptedEntity.getLookHelper().setLookPositionWithEntity(temptingPlayer, 30.0F, temptedEntity.getVerticalFaceSpeed());
        if (temptedEntity.getDistanceSqToEntity(temptingPlayer) < 6.25D) temptedEntity.getNavigator().clearPathEntity();
        else temptedEntity.getNavigator().tryMoveToEntityLiving(temptingPlayer, field_75282_b);
    }

    /** Whether the mob is following a player holding the item right now. */
    public boolean isRunning() {
        return isRunning;
    }
}
