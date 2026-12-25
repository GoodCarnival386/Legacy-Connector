package legacyconnector.v1_12_2.net.minecraft.item;

/** 1.12.2's splash potion: thrown (the modern item throws it), named "Splash Potion of ...". */
public class ItemSplashPotion extends ItemPotion {
    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        return legacyconnector.v1_12_2.net.minecraft.util.text.translation.I18n.translateToLocal(
                legacyconnector.v1_12_2.net.minecraft.potion.PotionUtils.getPotionFromItem(stack).getNamePrefixed("splash_potion.effect."));
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.util.ActionResult<ItemStack> onItemRightClick(legacyconnector.v1_12_2.net.minecraft.world.World world, legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player, legacyconnector.v1_12_2.net.minecraft.util.EnumHand hand) {
        return mcc$throw(world, player, hand, legacyconnector.v1_12_2.net.minecraft.init.SoundEvents.ENTITY_SPLASH_POTION_THROW, legacyconnector.v1_12_2.net.minecraft.util.SoundCategory.PLAYERS);
    }
}
