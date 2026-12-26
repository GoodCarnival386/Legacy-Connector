package legacyconnector.v1_7_10.net.minecraft.item;

/** The golden apple (and the enchanted one as its subtype): a food, so {@code instanceof ItemFood} holds for it. */
public class ItemAppleGold extends ItemFood {
    public ItemAppleGold(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    public ItemAppleGold(int heal, float saturation, boolean wolfMeat) {
        super(heal, saturation, wolfMeat);
        setHasSubtypes(true);
    }

    /** The enchanted one (damage above 0) glows. */
    @Override
    public boolean hasEffect(ItemStack stack) {
        return mcc$vanillaShell() ? super.hasEffect(stack) : stack.getItemDamage() > 0;
    }

    @Override
    public EnumRarity getRarity(ItemStack stack) {
        if (mcc$vanillaShell()) return super.getRarity(stack);
        return stack.getItemDamage() == 0 ? EnumRarity.rare : EnumRarity.epic;
    }

    /** Absorption for two minutes; the enchanted one also regeneration V for 30 seconds, resistance and fire resistance for five minutes. */
    @Override
    protected void onFoodEaten(ItemStack stack, legacyconnector.v1_7_10.net.minecraft.world.World world, legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer player) {
        if (!world.isRemote) player.addPotionEffect(new legacyconnector.v1_7_10.net.minecraft.potion.PotionEffect(legacyconnector.v1_7_10.net.minecraft.potion.Potion.absorption.id, 2400, 0));
        if (stack.getItemDamage() <= 0) {
            super.onFoodEaten(stack, world, player);
            return;
        }
        if (world.isRemote) return;
        player.addPotionEffect(new legacyconnector.v1_7_10.net.minecraft.potion.PotionEffect(legacyconnector.v1_7_10.net.minecraft.potion.Potion.regeneration.id, 600, 4));
        player.addPotionEffect(new legacyconnector.v1_7_10.net.minecraft.potion.PotionEffect(legacyconnector.v1_7_10.net.minecraft.potion.Potion.resistance.id, 6000, 0));
        player.addPotionEffect(new legacyconnector.v1_7_10.net.minecraft.potion.PotionEffect(legacyconnector.v1_7_10.net.minecraft.potion.Potion.fireResistance.id, 6000, 0));
    }

    @Override
    public void getSubItems(legacyconnector.v1_7_10.net.minecraft.item.Item item, legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs tab, java.util.List list) {
        if (mcc$vanillaShell()) {
            super.getSubItems(item, tab, list);
            return;
        }
        list.add(new ItemStack(item, 1, 0));
        list.add(new ItemStack(item, 1, 1));
    }
}
