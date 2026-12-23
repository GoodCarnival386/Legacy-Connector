package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.recipebook.ServerPlaceRecipe;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.phys.Vec3;

/** Recipe book placement and furnace recipe awards as 1.14 to 1.20.1 mods call them: single items, recipes instead of holders. */
public final class RecipePlacement1201 {
    private RecipePlacement1201() {}

    /** {@code placer.moveItemToGrid(slot, stack)}: one item like {@code stack} from the player's inventory into the slot; nothing when there is none. */
    public static void moveItemToGrid(ServerPlaceRecipe<?, ?> placer, Slot slot, ItemStack stack) {
        Inventory inventory = placer.inventory;
        int from = inventory.findSlotMatchingUnusedItem(stack);
        if (from == -1) return;
        ItemStack one = inventory.removeItem(from, 1);
        if (one.isEmpty()) return;
        if (slot.getItem().isEmpty()) slot.set(one);
        else slot.getItem().grow(1);
    }

    /** {@code furnace.getRecipesToAwardAndPopExperience(level, pos)}: the recipes of the holders 1.21.1 answers. */
    public static List<Recipe<?>> usedRecipes(AbstractFurnaceBlockEntity furnace, ServerLevel level, Vec3 pos) {
        List<Recipe<?>> recipes = new ArrayList<>();
        for (RecipeHolder<?> holder : furnace.getRecipesToAwardAndPopExperience(level, pos)) recipes.add(holder.value());
        return recipes;
    }
}
