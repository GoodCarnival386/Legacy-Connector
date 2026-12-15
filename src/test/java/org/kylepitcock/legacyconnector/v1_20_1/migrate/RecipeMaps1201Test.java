package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * 1.20.1 code that adds recipes after a data load by writing the manager's {@code recipes} and {@code byName} fields: the writes reach the 1.21.1
 * manager as holders, and its lookups see them.
 */
class RecipeMaps1201Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        if (dist.get(null) == null) dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static ShapelessRecipe recipe(net.minecraft.world.item.Item out) {
        return new ShapelessRecipe("", CraftingBookCategory.MISC, new ItemStack(out),
                net.minecraft.core.NonNullList.of(Ingredient.EMPTY, Ingredient.of(Items.OAK_PLANKS)));
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath("somemod", path);
    }

    private static RecipeManager loaded() {
        RecipeManager manager = new RecipeManager(net.minecraft.data.registries.VanillaRegistries.createLookup());
        manager.replaceRecipes(List.of(new RecipeHolder<>(id("from_json"), recipe(Items.STICK))));
        return manager;
    }

    @Test
    void aLibraryAddingCodeRecipesAfterTheLoadReachesTheManager() {
        RecipeManager manager = loaded();
        // mutableManager(): byName = new HashMap<>(byName); recipes = new HashMap<>(recipes); each type's map copied
        RecipeMaps1201.setByName(manager, new HashMap<>(RecipeMaps1201.byNameView(manager)));
        Round6Compat.setRecipes(manager, new HashMap<>(Round6Compat.recipes(manager)));
        Map<RecipeType<?>, Map<ResourceLocation, Recipe<?>>> recipes = Round6Compat.recipes(manager);
        for (RecipeType<?> t : List.copyOf(recipes.keySet())) recipes.put(t, new HashMap<>(recipes.get(t)));

        // registerAll: recipes.computeIfAbsent(type, ...).put(id, r) unless present, then byName.put(id, r)
        ShapelessRecipe added = recipe(Items.TORCH);
        Map<ResourceLocation, Recipe<?>> crafting = Round6Compat.recipes(manager).computeIfAbsent(added.getType(), t -> new HashMap<>());
        assertNull(crafting.get(id("code_recipe")));
        crafting.put(id("code_recipe"), added);
        RecipeMaps1201.byNameView(manager).put(id("code_recipe"), added);

        assertSame(added, manager.byKey(id("code_recipe")).orElseThrow().value());
        assertEquals(2, manager.getAllRecipesFor(RecipeType.CRAFTING).size(), "the json recipe and the code recipe, once each");
        assertTrue(manager.byKey(id("from_json")).isPresent(), "copying the maps back changed nothing");
        assertSame(added, Round6Compat.recipes(manager).get(RecipeType.CRAFTING).get(id("code_recipe")));
    }

    @Test
    void aJsonRecipeWithTheSameIdIsSeenAndARemovalReachesTheManager() {
        RecipeManager manager = loaded();
        Map<ResourceLocation, Recipe<?>> crafting = Round6Compat.recipes(manager).computeIfAbsent(RecipeType.CRAFTING, t -> new HashMap<>());
        assertTrue(crafting.containsKey(id("from_json")));
        assertNull(Round6Compat.recipes(manager).get(RecipeType.SMELTING), "a type without recipes is absent");
        assertFalse(Round6Compat.recipes(manager).computeIfAbsent(RecipeType.SMELTING, t -> new HashMap<>()).containsKey(id("from_json")));

        assertEquals(1, RecipeMaps1201.byNameView(manager).size());
        crafting.remove(id("from_json"));
        assertTrue(manager.byKey(id("from_json")).isEmpty());
        assertTrue(manager.getAllRecipesFor(RecipeType.CRAFTING).isEmpty());
    }
}
