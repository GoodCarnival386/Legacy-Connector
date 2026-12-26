package legacyconnector.v1_12_2.net.minecraft.item;

/** 1.12.2's lingering potion: thrown (the modern item throws it), named "Lingering Potion of ...". */
public class ItemLingeringPotion extends ItemPotion {
    @Override
    public String getItemStackDisplayName(ItemStack stack) {
        return legacyconnector.v1_12_2.net.minecraft.util.text.translation.I18n.translateToLocal(
                legacyconnector.v1_12_2.net.minecraft.potion.PotionUtils.getPotionFromItem(stack).getNamePrefixed("lingering_potion.effect."));
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.util.ActionResult<ItemStack> onItemRightClick(legacyconnector.v1_12_2.net.minecraft.world.World world, legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player, legacyconnector.v1_12_2.net.minecraft.util.EnumHand hand) {
        return mcc$throw(world, player, hand, legacyconnector.v1_12_2.net.minecraft.init.SoundEvents.ENTITY_LINGERINGPOTION_THROW, legacyconnector.v1_12_2.net.minecraft.util.SoundCategory.NEUTRAL);
    }

    /** Its cloud works for a quarter of the time. */
    @Override
    public void addInformation(ItemStack stack, legacyconnector.v1_12_2.net.minecraft.world.World world, java.util.List<String> tooltip, legacyconnector.v1_12_2.net.minecraft.client.util.ITooltipFlag flag) {
        legacyconnector.v1_12_2.net.minecraft.potion.PotionUtils.addPotionTooltip(stack, tooltip, 0.25F);
    }
}
