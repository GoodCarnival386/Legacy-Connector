package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** {@code getRecipes()} of a 1.20.1 mod: a new list each time, and each recipe's id is looked up in the first one only, until the manager has other recipes. */
class RecipeListIds1201Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static RecipeHolder<?> holder(String id) {
        return new RecipeHolder<>(ResourceLocation.parse(id), new SmeltingRecipe("", CookingBookCategory.MISC, Ingredient.of(Items.STONE), new ItemStack(Items.DIRT), 0f, 200));
    }

    private static List<ResourceLocation> ids(RecipeManager manager) {
        List<ResourceLocation> ids = new ArrayList<>();
        for (Recipe<?> r : RecipeCompat.getRecipes(manager)) ids.add(RecipeCompat.getId(r));
        return ids;
    }

    @Test
    void theIdsAreRememberedOnceForAllRecipesOfAManager() {
        RecipeManager manager = new RecipeManager(RegistryAccess.EMPTY);
        RecipeHolder<?> a = holder("mod:a"), b = holder("mod:b");
        manager.replaceRecipes(List.of(a, b));
        assertFalse(RecipeCompat.idsKnown(manager));
        List<ResourceLocation> first = ids(manager);
        assertEquals(List.of(a.id(), b.id()), first);
        assertTrue(RecipeCompat.idsKnown(manager));
        assertEquals(first, ids(manager));
    }

    @Test
    void otherRecipesAreLookedThroughAgain() {
        RecipeManager manager = new RecipeManager(RegistryAccess.EMPTY);
        manager.replaceRecipes(List.of(holder("mod:a")));
        ids(manager);
        RecipeHolder<?> later = holder("mod:later");
        manager.replaceRecipes(List.of(later));
        assertFalse(RecipeCompat.idsKnown(manager));
        assertEquals(List.of(later.id()), ids(manager));
    }

    /** KubeJS writes its own map into the manager; one that can change is looked through every time. */
    @Test
    void aMapThatCanChangeIsLookedThroughEveryTime() {
        RecipeManager manager = new RecipeManager(RegistryAccess.EMPTY);
        var map = new LinkedHashMap<ResourceLocation, RecipeHolder<?>>();
        RecipeHolder<?> a = holder("mod:a"), b = holder("mod:b");
        map.put(a.id(), a);
        manager.byName = map;
        assertEquals(List.of(a.id()), ids(manager));
        map.put(b.id(), b);
        assertEquals(List.of(a.id(), b.id()), ids(manager));
    }

    @Test
    void aRecipeSeenUnderAnotherIdAnswersTheManagersAfterTheNextList() {
        RecipeManager manager = new RecipeManager(RegistryAccess.EMPTY);
        RecipeHolder<?> a = holder("mod:a");
        manager.replaceRecipes(List.of(a));
        ids(manager);
        RecipeCompat.rememberId(a.value(), ResourceLocation.parse("mod:copy"));
        assertEquals(List.of(a.id()), ids(manager));
    }

    /** Another thread gives a recipe another id just after the first list has passed it. */
    @Test
    void anotherIdWhileTheFirstListIsMade() {
        RecipeHolder<?> a = holder("mod:a");
        boolean[] during = {true};
        RecipeManager manager = new RecipeManager(RegistryAccess.EMPTY) {
            @Override
            public java.util.Collection<RecipeHolder<?>> getRecipes() {
                var all = super.getRecipes();
                return new java.util.AbstractCollection<>() {
                    @Override
                    public java.util.Iterator<RecipeHolder<?>> iterator() {
                        var each = all.iterator();
                        return new java.util.Iterator<>() {
                            @Override
                            public boolean hasNext() {
                                boolean more = each.hasNext();
                                if (!more && during[0]) RecipeCompat.rememberId(a.value(), ResourceLocation.parse("mod:copy"));
                                return more;
                            }

                            @Override
                            public RecipeHolder<?> next() {
                                return each.next();
                            }
                        };
                    }

                    @Override
                    public int size() {
                        return all.size();
                    }
                };
            }
        };
        manager.replaceRecipes(List.of(a));
        RecipeCompat.getRecipes(manager);
        assertFalse(RecipeCompat.idsKnown(manager));
        during[0] = false;
        assertEquals(List.of(a.id()), ids(manager), "the next list has the manager's id again");
        assertEquals(List.of(a.id()), ids(manager));
        assertTrue(RecipeCompat.idsKnown(manager), "that list changed an id itself, so the one after it settles them");
    }

    /** As in 1.20.1, the list is the mod's own: it may sort it or take recipes out. */
    @Test
    void theListIsTheMods() {
        RecipeManager manager = new RecipeManager(RegistryAccess.EMPTY);
        manager.replaceRecipes(List.of(holder("mod:a"), holder("mod:b")));
        ids(manager);
        RecipeCompat.getRecipes(manager).clear();
        assertEquals(2, RecipeCompat.getRecipes(manager).size());
    }
}
