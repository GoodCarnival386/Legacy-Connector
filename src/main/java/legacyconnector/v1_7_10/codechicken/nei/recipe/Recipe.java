package legacyconnector.v1_7_10.codechicken.nei.recipe;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import legacyconnector.v1_7_10.codechicken.nei.NEIServerUtils;
import legacyconnector.v1_7_10.codechicken.nei.PositionedStack;
import legacyconnector.v1_7_10.codechicken.nei.api.ItemInfo;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;

/** A recipe as data (what a mod hands to the bookmarks, or names to open one page): the later NEI's, for the members mods use. */
public class Recipe {
    private final String handlerName;
    private final List<RecipeIngredient> ingredients, results;
    private RecipeId recipeId;

    private Recipe(String handlerName, List<RecipeIngredient> ingredients, List<RecipeIngredient> results) {
        this.handlerName = handlerName;
        this.ingredients = List.copyOf(ingredients);
        this.results = List.copyOf(results);
    }

    public static Recipe of(IRecipeHandler handler, int recipe) {
        return new Recipe(GuiRecipeTab.getHandlerInfo(handler).getHandlerName(), parts(handler.getIngredientStacks(recipe)), parts(handler.getResultStacks(recipe)));
    }

    public static Recipe of(List<?> results, String handlerName, List<?> ingredients) {
        return new Recipe(handlerName, parts(ingredients), parts(results));
    }

    public static Recipe of(RecipeHandlerRef ref) {
        return of(ref.handler, ref.recipeIndex);
    }

    private static List<RecipeIngredient> parts(List<?> from) {
        List<RecipeIngredient> out = new ArrayList<>();
        for (Object o : from) {
            if (o instanceof NBTTagCompound tag) o = StackInfo.loadFromNBT(tag);
            if (o instanceof PositionedStack p) out.add(RecipeIngredient.of(p));
            else if (o instanceof ItemStack s) out.add(RecipeIngredient.of(0, 0, 16, 16, List.of(s), 10000, 0));
            else if (o instanceof RecipeIngredient r) out.add(r.copy());
        }
        return out;
    }

    public String getHandlerName() {
        return handlerName;
    }

    public List<RecipeIngredient> getResults() {
        return results;
    }

    public List<RecipeIngredient> getIngredients() {
        return ingredients;
    }

    public ItemStack getResult() {
        return getResult(null);
    }

    /** {@code wanted}, or the main result, with the amount all of its result slots give together. */
    public ItemStack getResult(ItemStack wanted) {
        if (results.isEmpty()) return null;
        if (wanted == null) wanted = getMainResult(results, RecipeIngredient::getItemStack).getItemStack();
        int amount = 0;
        for (RecipeIngredient r : results) if (r.contains(wanted)) amount += r.getAmount();
        return StackInfo.withAmount(wanted, amount);
    }

    /** The first result that is no empty container, else the first. */
    public static <T> T getMainResult(List<T> results, Function<T, ItemStack> stack) {
        for (T t : results) {
            ItemStack s = stack.apply(t);
            if (!legacyconnector.v1_7_10.net.minecraftforge.fluids.FluidContainerRegistry.isContainer(s) || StackInfo.getFluid(s) != null) return t;
        }
        return results.isEmpty() ? null : results.get(0);
    }

    public RecipeId getRecipeId() {
        if (recipeId == null) recipeId = RecipeId.of(getResult(), handlerName, ingredients);
        return recipeId;
    }

    public void setCustomRecipeId(RecipeId id) {
        recipeId = id;
    }

    public Recipe copy() {
        Recipe copy = new Recipe(handlerName, parts(ingredients), parts(results));
        copy.recipeId = recipeId;
        return copy;
    }

    /** What tells one recipe from the others of all handlers: the handler, the result and the ingredients (in order only for shaped recipes). */
    public static class RecipeId {
        private final String handlerName;
        private final List<ItemStack> ingredients;
        private final ItemStack result;

        protected RecipeId(ItemStack result, String handlerName, List<ItemStack> ingredients) {
            this.result = result == null ? null : StackInfo.withAmount(result, 0);
            this.handlerName = handlerName;
            this.ingredients = new ArrayList<>(ingredients);
            if (isShapedRecipe()) return;
            Map<ItemStack, String> keys = new IdentityHashMap<>();
            for (ItemStack s : this.ingredients) keys.put(s, String.valueOf(StackInfo.itemStackToNBT(s, false)));
            this.ingredients.sort(Comparator.comparing(keys::get));
        }

        public static RecipeId of(Object result, String handlerName, Iterable<?> ingredients) {
            return new RecipeId(stack(result), handlerName, stacks(ingredients));
        }

        public static RecipeId of(IRecipeHandler handler, int recipe) {
            return of(handler, recipe, handler.getIngredientStacks(recipe));
        }

        public static RecipeId of(IRecipeHandler handler, int recipe, List<PositionedStack> ingredients) {
            PositionedStack main = getMainResult(handler.getResultStacks(recipe), p -> p.items[0]);
            return new RecipeId(stack(main), GuiRecipeTab.getHandlerInfo(handler).getHandlerName(), stacks(ingredients));
        }

        private static List<ItemStack> stacks(Iterable<?> from) {
            List<ItemStack> out = new ArrayList<>();
            for (Object o : from) {
                ItemStack s = stack(o);
                if (s != null) out.add(s.copy());
            }
            return out;
        }

        private static ItemStack stack(Object o) {
            if (o instanceof PositionedStack p) return lowest(java.util.Arrays.asList(p.items));
            if (o instanceof RecipeIngredient r) return lowest(r.getPermutations());
            if (o instanceof NBTTagCompound tag) return StackInfo.loadFromNBT(tag);
            return o instanceof ItemStack s ? s : null;
        }

        /** Of one slot's alternatives the one with the lowest damage, then the first name: the same whichever is showing. */
        private static ItemStack lowest(List<ItemStack> of) {
            ItemStack least = of.get(0);
            for (ItemStack s : of) if (s.getItem() != null && less(s, least) && !ItemInfo.isHidden(s)) least = s;
            return least.copy();
        }

        private static boolean less(ItemStack a, ItemStack b) {
            if (a.getItemDamage() != b.getItemDamage()) return a.getItemDamage() < b.getItemDamage();
            String one = name(a), other = name(b);
            return one != null && (other == null || one.compareTo(other) < 0);
        }

        private static String name(ItemStack s) {
            return s.getItem() == null ? null : legacyconnector.v1_7_10.net.minecraft.item.Item.itemRegistry.getNameForObject(s.getItem());
        }

        public String getHandlerName() {
            return handlerName;
        }

        public ItemStack getResult() {
            return result;
        }

        public List<ItemStack> getIngredients() {
            return new ArrayList<>(ingredients);
        }

        public boolean equalsIngredients(List<PositionedStack> stacks) {
            if (stacks.size() != ingredients.size()) return false;
            for (int i = 0; i < stacks.size(); i++) {
                if (!anyOf(stacks.get(i), isShapedRecipe() ? ingredients.subList(i, i + 1) : ingredients)) return false;
            }
            return true;
        }

        private static boolean anyOf(PositionedStack slot, List<ItemStack> in) {
            for (ItemStack s : slot.items) for (ItemStack i : in) if (StackInfo.equalItemAndNBT(s, i, true)) return true;
            return false;
        }

        public boolean isShapedRecipe() {
            return "codechicken.nei.recipe.ShapedRecipeHandler".equals(handlerName) || "fox.spiteful.avaritia.compat.nei.ExtremeShapedRecipeHandler".equals(handlerName);
        }

        @Override
        public int hashCode() {
            return Objects.hash(handlerName, ingredients.size());
        }

        @Override
        public boolean equals(Object o) {
            if (this == o) return true;
            if (!(o instanceof RecipeId other) || !Objects.equals(handlerName, other.handlerName) || ingredients.size() != other.ingredients.size()) return false;
            if (isShapedRecipe() && result != null && other.result != null && !StackInfo.equalItemAndNBT(result, other.result, true)) return false;
            for (int i = 0; i < ingredients.size(); i++) if (!StackInfo.equalItemAndNBT(ingredients.get(i), other.ingredients.get(i), true)) return false;
            return true;
        }

        public RecipeId copy() {
            return new RecipeId(result, handlerName, ingredients);
        }
    }

    /** One slot: its alternatives and the one that counts. */
    public static class RecipeIngredient {
        protected final ItemStack[] items;
        protected int activeIndex;
        protected int amount;
        protected int chance;
        protected int relx, rely, width, height;

        public RecipeIngredient(int relx, int rely, int width, int height, List<ItemStack> items, int chance, int activeIndex) {
            this.items = items.stream().map(ItemStack::copy).toArray(ItemStack[]::new);
            this.relx = relx;
            this.rely = rely;
            this.width = width;
            this.height = height;
            this.chance = chance;
            this.activeIndex = activeIndex;
            this.amount = StackInfo.getAmount(this.items[activeIndex]);
        }

        public static RecipeIngredient of(PositionedStack stack) {
            List<ItemStack> shown = new ArrayList<>();
            for (ItemStack s : stack.items) if (!ItemInfo.isHidden(s)) shown.add(s);
            if (shown.isEmpty()) shown.addAll(java.util.Arrays.asList(stack.items));
            int active = 0;
            for (int i = 0; i < shown.size(); i++) {
                if (!NEIServerUtils.areStacksSameTypeCraftingWithNBT(stack.item, shown.get(i))) continue;
                active = i;
                break;
            }
            return of(stack.relx, stack.rely, stack.width, stack.height, shown, stack.getChance(), active);
        }

        public static RecipeIngredient of(int relx, int rely, int width, int height, List<ItemStack> items, int chance, int activeIndex) {
            return new RecipeIngredient(relx, rely, width, height, items, chance, activeIndex);
        }

        public int getAmount() {
            return amount;
        }

        public int getChance() {
            return chance;
        }

        public ItemStack getItemStack() {
            return items[activeIndex];
        }

        public void setActiveIndex(int index) {
            activeIndex = Math.max(0, Math.min(index, items.length - 1));
            amount = StackInfo.getAmount(items[activeIndex]);
        }

        public boolean contains(ItemStack stack) {
            ItemStack wanted = StackInfo.withAmount(stack, 0);
            for (ItemStack s : items) if (NEIServerUtils.areStacksSameTypeWithNBT(wanted, StackInfo.withAmount(s, 0))) return true;
            return false;
        }

        public List<ItemStack> getPermutations() {
            return java.util.Arrays.asList(items);
        }

        public RecipeIngredient copy() {
            return new RecipeIngredient(relx, rely, width, height, getPermutations(), chance, activeIndex);
        }
    }
}
