package legacyconnector.v1_7_10.codechicken.nei.util;

import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/** NEI's list of the English item names, which a player can have it write to show them beside a translation. The layer writes none: no second name. */
public class ItemUntranslator {
    private static final ItemUntranslator INSTANCE = new ItemUntranslator();

    public static ItemUntranslator getInstance() {
        return INSTANCE;
    }

    public String getItemStackDisplayName(ItemStack stack) {
        return "";
    }
}
