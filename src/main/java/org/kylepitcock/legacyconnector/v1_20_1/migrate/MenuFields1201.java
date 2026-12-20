package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SmithingRecipe;

/**
 * Menu fields whose type 1.21.1 changed, for mods' mixins that {@code @Shadow} them ({@code $get$} rows of {@code mc-calls.tsv}). 1.20.1's
 * {@code SmithingMenu.selectedRecipe} was the recipe; 1.21.1 keeps a {@code RecipeHolder} of it, so a shadow of the old type reads the holder's recipe.
 */
public final class MenuFields1201 {
    private MenuFields1201() {
    }

    private static final VarHandle SELECTED_RECIPE = handle();

    private static VarHandle handle() {
        try {
            return MethodHandles.privateLookupIn(SmithingMenu.class, MethodHandles.lookup()).findVarHandle(SmithingMenu.class, "selectedRecipe", RecipeHolder.class);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return null;
        }
    }

    /** The recipe the smithing menu shows a result of (1.20.1 {@code SmithingMenu.selectedRecipe}), null when none. */
    public static SmithingRecipe selectedRecipe(SmithingMenu menu) {
        if (menu == null || SELECTED_RECIPE == null) return null;
        return SELECTED_RECIPE.get(menu) instanceof RecipeHolder<?> holder && holder.value() instanceof SmithingRecipe recipe ? recipe : null;
    }
}
