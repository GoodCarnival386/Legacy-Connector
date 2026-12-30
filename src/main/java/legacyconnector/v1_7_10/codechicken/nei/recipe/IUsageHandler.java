package legacyconnector.v1_7_10.codechicken.nei.recipe;

public interface IUsageHandler extends IRecipeHandler {
    IUsageHandler getUsageHandler(String inputId, Object... ingredients);

    /** The uses, and all recipes of the handler where the item is one of its machines. */
    default IUsageHandler getUsageAndCatalystHandler(String inputId, Object... ingredients) {
        return getUsageHandler(inputId, ingredients);
    }
}
