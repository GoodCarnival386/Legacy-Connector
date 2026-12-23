package legacyconnector.vb1_7_3.net.minecraft.recipe;

import legacyconnector.vb1_7_3.net.minecraft.inventory.CraftingInventory;
import legacyconnector.vb1_7_3.net.minecraft.item.ItemStack;

/** Beta 1.7.3 {@code ShapedRecipes}: the cells row by row, null for an empty one; damage -1 takes any. */
public class ShapedRecipe implements CraftingRecipe {
    public int width;
    public int height;
    public ItemStack[] input;
    public ItemStack output;
    public int outputId;

    public ShapedRecipe(int width, int height, ItemStack[] input, ItemStack output) {
        this.outputId = output.itemId;
        this.width = width;
        this.height = height;
        this.input = input;
        this.output = output;
    }

    @Override
    public ItemStack getOutput() {
        return output;
    }

    @Override
    public boolean matches(CraftingInventory grid) {
        for (int x = 0; x <= 3 - width; x++) {
            for (int y = 0; y <= 3 - height; y++) if (matchesPattern(grid, x, y, true) || matchesPattern(grid, x, y, false)) return true;
        }
        return false;
    }

    private boolean matchesPattern(CraftingInventory grid, int left, int top, boolean mirrored) {
        for (int x = 0; x < 3; x++) {
            for (int y = 0; y < 3; y++) {
                int column = x - left, row = y - top;
                ItemStack wanted = null;
                if (column >= 0 && row >= 0 && column < width && row < height) wanted = input[(mirrored ? width - column - 1 : column) + row * width];
                ItemStack there = grid.getStack(x, y);
                if (there == null && wanted == null) continue;
                if (there == null || wanted == null || !mcc$takes(wanted, there)) return false;
            }
        }
        return true;
    }

    static boolean mcc$takes(ItemStack wanted, ItemStack there) {
        return wanted.itemId == there.itemId && (wanted.getDamage() == -1 || wanted.getDamage() == there.getDamage());
    }

    @Override
    public ItemStack craft(CraftingInventory grid) {
        return new ItemStack(output.itemId, output.count, output.getDamage());
    }

    @Override
    public int getSize() {
        return width * height;
    }
}
