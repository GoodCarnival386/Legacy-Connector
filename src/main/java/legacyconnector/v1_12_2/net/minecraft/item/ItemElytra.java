package legacyconnector.v1_12_2.net.minecraft.item;

/** 1.12.2 elytra (432 uses, worn on the chest): usable for gliding until one point of durability is left. */
public class ItemElytra extends Item {
    public ItemElytra() {
        this.maxStackSize = 1;
        setMaxDamage(432);
        setCreativeTab(legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs.TRANSPORTATION);
        addPropertyOverride(new legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation("broken"), (stack, world, entity) -> isUsable(stack) ? 0.0F : 1.0F);
        legacyconnector.v1_12_2.net.minecraft.block.BlockDispenser.DISPENSE_BEHAVIOR_REGISTRY.putObject(this, ItemArmor.DISPENSER_BEHAVIOR);
    }

    /** Whether the wings still carry (they break at the last point). */
    public static boolean isUsable(ItemStack stack) {
        return stack.getItemDamage() < stack.getMaxDamage() - 1;
    }

    @Override
    public boolean getIsRepairable(ItemStack toRepair, ItemStack repair) {
        return repair.getItem() == legacyconnector.v1_12_2.net.minecraft.init.Items.LEATHER;
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.util.ActionResult<ItemStack> onItemRightClick(legacyconnector.v1_12_2.net.minecraft.world.World world, legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player, legacyconnector.v1_12_2.net.minecraft.util.EnumHand hand) {
        return ItemArmor.mcc$putOn(player, hand);
    }
}
