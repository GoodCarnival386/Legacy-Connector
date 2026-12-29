package testmod1710;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemFishFood;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/** A mod's class for the game's fish, with two species of its own (4 and 7). */
public class SwappedFish extends ItemFishFood {
    public final boolean cooked;

    public SwappedFish(boolean cooked) {
        super(cooked);
        this.cooked = cooked;
    }

    @Override
    public String getUnlocalizedName(ItemStack stack) {
        return stack.getItemDamage() < 4 ? super.getUnlocalizedName(stack) : "item.species." + stack.getItemDamage();
    }

    @Override
    @SuppressWarnings({"rawtypes", "unchecked"})
    public void getSubItems(Item item, CreativeTabs tab, List list) {
        for (int meta : new int[] {0, 1, 2, 3, 4, 7}) list.add(new ItemStack(item, 1, meta));
    }
}
