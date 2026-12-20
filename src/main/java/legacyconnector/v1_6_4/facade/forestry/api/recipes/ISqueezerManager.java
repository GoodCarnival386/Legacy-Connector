package legacyconnector.v1_6_4.facade.forestry.api.recipes;

/**
 * Facade of the 1.7.10 Forestry API's {@code ISqueezerManager} for 1.4.7 to 1.6.4 mods (see {@code Hierarchy.facadeOf}): the Forestry API of those
 * versions took Forge's {@code LiquidStack} where the 1.7.10 one takes {@code FluidStack}; the loader links such calls here, the manager
 * first, and the liquids are converted to fluids. Never instantiated.
 */
public final class ISqueezerManager {
    private ISqueezerManager() {}

    public static void addRecipe(legacyconnector.v1_7_10.forestry.api.recipes.ISqueezerManager self, int timePerItem, legacyconnector.v1_7_10.net.minecraft.item.ItemStack[] resources, legacyconnector.v1_6_4.net.minecraftforge.liquids.LiquidStack liquid) {
        self.addRecipe(timePerItem, resources, org.kylepitcock.legacyconnector.v1_6_4.bridge.Liquids164.toFluid(liquid));
    }

    public static void addRecipe(legacyconnector.v1_7_10.forestry.api.recipes.ISqueezerManager self, int timePerItem, legacyconnector.v1_7_10.net.minecraft.item.ItemStack[] resources, legacyconnector.v1_6_4.net.minecraftforge.liquids.LiquidStack liquid, legacyconnector.v1_7_10.net.minecraft.item.ItemStack remnants, int chance) {
        self.addRecipe(timePerItem, resources, org.kylepitcock.legacyconnector.v1_6_4.bridge.Liquids164.toFluid(liquid), remnants, chance);
    }
}
