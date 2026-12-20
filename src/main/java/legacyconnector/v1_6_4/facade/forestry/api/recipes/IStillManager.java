package legacyconnector.v1_6_4.facade.forestry.api.recipes;

/**
 * Facade of the 1.7.10 Forestry API's {@code IStillManager} for 1.4.7 to 1.6.4 mods (see {@code Hierarchy.facadeOf}): the Forestry API of those
 * versions took Forge's {@code LiquidStack} where the 1.7.10 one takes {@code FluidStack}; the loader links such calls here, the manager
 * first, and the liquids are converted to fluids. Never instantiated.
 */
public final class IStillManager {
    private IStillManager() {}

    public static void addRecipe(legacyconnector.v1_7_10.forestry.api.recipes.IStillManager self, int timePerUnit, legacyconnector.v1_6_4.net.minecraftforge.liquids.LiquidStack input, legacyconnector.v1_6_4.net.minecraftforge.liquids.LiquidStack output) {
        self.addRecipe(timePerUnit, org.kylepitcock.legacyconnector.v1_6_4.bridge.Liquids164.toFluid(input), org.kylepitcock.legacyconnector.v1_6_4.bridge.Liquids164.toFluid(output));
    }
}
