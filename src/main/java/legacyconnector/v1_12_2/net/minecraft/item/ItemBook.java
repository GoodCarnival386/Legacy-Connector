package legacyconnector.v1_12_2.net.minecraft.item;

/** 1.12.2 book: enchantable while it is a single one. */
public class ItemBook extends Item {
    @Override
    public boolean isEnchantable(ItemStack stack) {
        return stack.getCount() == 1;
    }

    @Override
    public int getItemEnchantability() {
        return 1;
    }
}
