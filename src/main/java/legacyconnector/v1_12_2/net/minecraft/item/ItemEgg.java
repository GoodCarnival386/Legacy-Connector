package legacyconnector.v1_12_2.net.minecraft.item;

import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.entity.projectile.EntityEgg;
import legacyconnector.v1_12_2.net.minecraft.init.SoundEvents;
import legacyconnector.v1_12_2.net.minecraft.stats.StatList;
import legacyconnector.v1_12_2.net.minecraft.util.ActionResult;
import legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.util.SoundCategory;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 egg: thrown on use. */
public class ItemEgg extends Item {
    public ItemEgg() {
        this.maxStackSize = 16;
        setCreativeTab(CreativeTabs.MATERIALS);
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(World worldIn, EntityPlayer playerIn, EnumHand handIn) {
        ItemStack itemstack = playerIn.getHeldItem(handIn);
        if (!playerIn.mcc$get$capabilities().mcc$get$isCreativeMode()) itemstack.shrink(1);
        worldIn.playSound(null, playerIn.mcc$get$posX(), playerIn.mcc$get$posY(), playerIn.mcc$get$posZ(), SoundEvents.ENTITY_EGG_THROW, SoundCategory.PLAYERS, 0.5F, 0.4F / (itemRand.nextFloat() * 0.4F + 0.8F));
        if (!worldIn.isRemote) {
            EntityEgg thrown = new EntityEgg(worldIn, playerIn);
            thrown.shoot(playerIn, playerIn.mcc$get$rotationPitch(), playerIn.mcc$get$rotationYaw(), 0.0F, 1.5F, 1.0F);
            worldIn.spawnEntity(thrown);
        }
        playerIn.addStat(StatList.getObjectUseStats(this));
        return new ActionResult<>(EnumActionResult.SUCCESS, itemstack);
    }
}
