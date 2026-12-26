package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.Objects;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Every item: 1.20.1's {@code Item.isEdible()} and {@code getFoodProperties()}, put back for mods' hooks ({@code ItemFoodHooksLegacy1201Mixin}: a mod makes
 * another mod's pie edible, or changes what an item feeds). 1.21.1 asks a stack for its food component; the stack then asks these two.
 */
public interface LegacyItemFood {
    boolean legacyconnector$hookedEdible();

    FoodProperties legacyconnector$hookedFood();

    /** {@code stack.getFoodProperties(entity)}: {@code food} unless a hook changed what the item answers. */
    static FoodProperties ask(ItemStack stack, FoodProperties food) {
        Item item = stack.getItem();
        // a class that overrides them answers through its bridge already, and a stack (or an item's own 1.21.1 method) with a food of its own keeps it
        if (item instanceof LegacyEdible || item instanceof LegacyFoodSource || !(item instanceof LegacyItemFood hooks)) return food;
        if (!Objects.equals(food, item.components().get(DataComponents.FOOD))) return food;
        return answer(food, FoodMeat1201.ofItem(item), hooks.legacyconnector$hookedEdible(), hooks.legacyconnector$hookedFood());
    }

    /** {@code food}: the stack's; {@code own}: what the unhooked methods answer; then what they answered. */
    static <F> F answer(F food, F own, boolean edible, F asked) {
        if (!edible) return null;
        return Objects.equals(asked, own) ? food : asked;
    }
}
