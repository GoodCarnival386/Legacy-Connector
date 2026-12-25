package legacyconnector.vb1_7_3.net.minecraft.recipe;

import java.util.ArrayList;
import java.util.List;

import legacyconnector.vb1_7_3.net.minecraft.inventory.CraftingInventory;
import legacyconnector.vb1_7_3.net.minecraft.item.ItemStack;

/** Beta 1.7.3 {@code ShapelessRecipes}: the stacks in any order; damage -1 takes any. */
public class ShapelessRecipe implements CraftingRecipe {
    public ItemStack output;
    public List input;

    public ShapelessRecipe(ItemStack output, List input) {
        this.output = output;
        this.input = input;
    }

    @Override
    public ItemStack getOutput() {
        return output;
    }

    @Override
    public boolean matches(CraftingInventory grid) {
        List<Object> left = new ArrayList<>(input);
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                ItemStack there = grid.getStack(y, x);
                if (there == null) continue;
                boolean taken = false;
                for (Object wanted : left) {
                    if (ShapedRecipe.mcc$takes((ItemStack) wanted, there)) {
                        taken = true;
                        left.remove(wanted);
                        break;
                    }
                }
                if (!taken) return false;
            }
        }
        return left.isEmpty();
    }

    @Override
    public ItemStack craft(CraftingInventory grid) {
        return output.copy();
    }

    @Override
    public int getSize() {
        return input.size();
    }
}
