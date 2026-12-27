package legacyconnector.v1_12_2.net.minecraft.item;

import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.init.SoundEvents;
import legacyconnector.v1_12_2.net.minecraft.util.SoundCategory;
import legacyconnector.v1_12_2.net.minecraft.util.math.MathHelper;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 chorus fruit: eating it moves the eater to a random place nearby. */
public class ItemChorusFruit extends ItemFood {
    public ItemChorusFruit(int amount, float saturation) {
        super(amount, saturation, false);
    }

    @Override
    public ItemStack onItemUseFinish(ItemStack stack, World worldIn, EntityLivingBase entityLiving) {
        ItemStack left = super.onItemUseFinish(stack, worldIn, entityLiving);
        if (worldIn.isRemote) return left;
        double x = Entity.mcc$get$posX(entityLiving), y = Entity.mcc$get$posY(entityLiving), z = Entity.mcc$get$posZ(entityLiving);
        for (int i = 0; i < 16; ++i) {
            double toX = Entity.mcc$get$posX(entityLiving) + (entityLiving.getRNG().nextDouble() - 0.5D) * 16.0D;
            double toY = MathHelper.clamp(Entity.mcc$get$posY(entityLiving) + (double) (entityLiving.getRNG().nextInt(16) - 8), 0.0D, (double) (worldIn.getActualHeight() - 1));
            double toZ = Entity.mcc$get$posZ(entityLiving) + (entityLiving.getRNG().nextDouble() - 0.5D) * 16.0D;
            if (entityLiving.isRiding()) entityLiving.dismountRidingEntity();
            if (entityLiving.attemptTeleport(toX, toY, toZ)) {
                worldIn.playSound(null, x, y, z, SoundEvents.ITEM_CHORUS_FRUIT_TELEPORT, SoundCategory.PLAYERS, 1.0F, 1.0F);
                entityLiving.playSound(SoundEvents.ITEM_CHORUS_FRUIT_TELEPORT, 1.0F, 1.0F);
                break;
            }
        }
        if (entityLiving instanceof EntityPlayer player) player.getCooldownTracker().setCooldown(this, 20);
        return left;
    }
}
