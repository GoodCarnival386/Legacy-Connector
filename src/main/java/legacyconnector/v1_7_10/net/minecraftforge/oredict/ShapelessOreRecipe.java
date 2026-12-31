package legacyconnector.v1_7_10.net.minecraftforge.oredict;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.inventory.InventoryCrafting;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.item.crafting.IRecipe;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** Shapeless counterpart of {@link ShapedOreRecipe}; translated to {@code minecraft:crafting_shapeless}. */
public class ShapelessOreRecipe implements IRecipe {
    private final ItemStack output;
    public final Object[] mcc$args;

    // Forge's private field, read reflectively by recipe viewers.
    private final java.util.ArrayList<Object> input = new java.util.ArrayList<>();

    public ShapelessOreRecipe(Block result, Object... recipe) {
        this(new ItemStack(result), recipe);
    }

    public ShapelessOreRecipe(Item result, Object... recipe) {
        this(new ItemStack(result), recipe);
    }

    public ShapelessOreRecipe(ItemStack result, Object... recipe) {
        this.output = result.copy();
        this.mcc$args = recipe;
        for (Object o : recipe) {
            if (o instanceof legacyconnector.v1_7_10.net.minecraft.block.Block b) input.add(new ItemStack(b, 1, 32767));
            else if (o instanceof Item it) input.add(new ItemStack(it, 1, 32767));
            else input.add(OreDictionary.mcc$ingredient(o));
        }
    }

    public java.util.ArrayList<Object> getInput() {
        java.util.ArrayList<Object> out = new java.util.ArrayList<>();
        for (Object o : input) out.add(o instanceof String name ? OreDictionary.getOres(name) : o);
        return out;
    }

    @Override
    public ItemStack getCraftingResult(InventoryCrafting inv) {
        return output.copy();
    }

    @Override
    public int getRecipeSize() {
        return mcc$args.length;
    }

    @Override
    public ItemStack getRecipeOutput() {
        return output;
    }

    /** For a view of the game's recipe: per ingredient what the game's takes besides the stacks shown here. Only matching reads it. */
    private java.util.List<java.util.List<ItemStack>> mcc$also;

    public void mcc$alsoTakes(java.util.List<java.util.List<ItemStack>> perIngredient) {
        mcc$also = perIngredient;
        mcc$resolved = null;
    }

    private java.util.List<Object> mcc$resolved;
    private long mcc$resolvedAt = -1;

    /** {@link #getInput()} for matching, kept while the ore dictionary is unchanged (see {@link ShapedOreRecipe}). */
    private java.util.List<Object> mcc$resolved() {
        long stamp = OreDictionary.mcc$stamp();
        java.util.List<Object> list = mcc$resolved;
        if (list == null || mcc$resolvedAt != stamp) {
            java.util.ArrayList<Object> now = getInput();
            if (mcc$also != null) for (int i = 0; i < now.size(); i++) now.set(i, OreDictionary.mcc$with(now.get(i), mcc$also.get(i)));
            list = java.util.Collections.unmodifiableList(now);
            mcc$resolved = list;
            mcc$resolvedAt = stamp;
        }
        return list;
    }

    /** Forge's matching (see {@link ShapedOreRecipe#matches}): every non-empty slot must use up one distinct ingredient, none may be left over. */
    @Override
    public boolean matches(InventoryCrafting inv, World world) {
        java.util.ArrayList<Object> required = new java.util.ArrayList<>(mcc$resolved());
        for (int i = 0; i < inv.getSizeInventory(); i++) {
            ItemStack slot = inv.getStackInSlot(i);
            if (slot == null) continue;
            boolean inRecipe = false;
            for (java.util.Iterator<Object> it = required.iterator(); it.hasNext();) {
                Object next = it.next();
                boolean match = false;
                if (next instanceof ItemStack want) match = OreDictionary.itemMatches(want, slot, false);
                else if (next instanceof java.util.List<?> options) {
                    for (Object o : options) {
                        if (o instanceof ItemStack item && OreDictionary.itemMatches(item, slot, false)) {
                            match = true;
                            break;
                        }
                    }
                }
                if (match) {
                    inRecipe = true;
                    it.remove();
                    break;
                }
            }
            if (!inRecipe) return false;
        }
        return required.isEmpty();
    }
}
