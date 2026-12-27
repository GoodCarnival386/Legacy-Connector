package legacyconnector.v1_12_2.net.minecraft.item;

import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;

/** 1.12.2 coal: metadata 1 is charcoal. */
public class ItemCoal extends Item {
    public ItemCoal() {
        setHasSubtypes(true);
        setMaxDamage(0);
        setCreativeTab(CreativeTabs.MATERIALS);
    }

    @Override
    protected String defaultKey(ItemStack stack) {
        return stack.mcc$rawDamage() == 1 ? "item.charcoal" : "item.coal";
    }

    @Override
    public void getSubItems(CreativeTabs tab, NonNullList<ItemStack> items) {
        if (!isInCreativeTab(tab)) return;
        items.add(new ItemStack(this, 1, 0));
        items.add(new ItemStack(this, 1, 1));
    }
}
