package legacyconnector.v1_7_10.codechicken.nei.recipe;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.codechicken.nei.PositionedStack;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.kylebeep.legacyconnector.compat.nei.NeiBridge;

/** GTNH NEI: the machines that run a handler's recipes, kept by the layer for the recipe viewer. */
public class RecipeCatalysts {
    /** Does nothing in NEI either (an old form); {@code API.addRecipeCatalyst} is the one that adds. */
    public static void addRecipeCatalyst(List<ItemStack> stacks, Class<? extends IRecipeHandler> handler) {
    }

    /** The machines of the handler, all at (0, 0): NEI's recipe page places them. */
    public static List<PositionedStack> getRecipeCatalysts(String handlerId) {
        return NeiBridge.catalysts(handlerId).stream().map(stack -> new PositionedStack(stack, 0, 0, false)).toList();
    }

    public static List<PositionedStack> getRecipeCatalysts(IRecipeHandler handler) {
        return getRecipeCatalysts(getRecipeID(handler));
    }

    /** Always empty in NEI: the machines are kept by the handler's id. */
    public static List<PositionedStack> getRecipeCatalysts(Class<? extends IRecipeHandler> handler) {
        return new ArrayList<>();
    }

    public static void putRecipeCatalysts(String handlerId, List<ItemStack> stacks) {
        NeiBridge.putCatalysts(handlerId, stacks);
    }

    public static void removeRecipeCatalyst(String handlerId, ItemStack stack) {
        NeiBridge.removeCatalyst(handlerId, stack);
    }

    public static boolean containsCatalyst(IRecipeHandler handler, ItemStack stack) {
        return containsCatalyst(getRecipeID(handler), stack);
    }

    public static boolean containsCatalyst(String handlerId, ItemStack stack) {
        return NeiBridge.isCatalyst(handlerId, stack);
    }

    public static String getRecipeID(IRecipeHandler handler) {
        return NeiBridge.handlerId(handler);
    }

    /** NEI reads its own list of machines here; what the mods registered stays. */
    public static void loadCatalystInfo() {
    }
}
