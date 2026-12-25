package org.kylebeep.legacyconnector.v1_11_2.bridge;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.inventory.InventoryCrafting;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.CraftingManager;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.IRecipe;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraftforge.registries.IForgeRegistryEntry;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.LoadingModList;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** {@code CraftingManager.getInstance().getRecipeList()} of a 1.10/1.11 mod writes through to the recipe registry (Botania reads back the recipe it just added). */
class RecipeListWriteThrough1112Test {
    @BeforeAll
    static void bootstrap() throws ReflectiveOperationException {
        var dist = FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, Dist.CLIENT);
        LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static final class Dummy extends IForgeRegistryEntry.Impl<IRecipe> implements IRecipe {
        @Override
        public boolean matches(InventoryCrafting inv, World worldIn) {
            return false;
        }

        @Override
        public ItemStack getCraftingResult(InventoryCrafting inv) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean canFit(int width, int height) {
            return true;
        }

        @Override
        public ItemStack getRecipeOutput() {
            return ItemStack.EMPTY;
        }
    }

    @Test
    void addIsReadBackAsTheLastRecipeAndSetAndRemoveFollowTheRegistry() {
        Dummy first = new Dummy();
        first.setRegistryName(new ResourceLocation("lcwt", "first"));
        List<IRecipe> list = Redirects1112.getRecipeList(null);
        list.add(first);
        assertSame(first, list.get(list.size() - 1));
        assertSame(first, CraftingManager.REGISTRY.getObject(new ResourceLocation("lcwt", "first")));
        assertSame(first, Redirects1112.getRecipeList(null).get(Redirects1112.getRecipeList(null).size() - 1));

        // set: the new recipe takes the name of the old one (the registry would keep the first of two under one name)
        Dummy second = new Dummy();
        IRecipe old = list.set(list.size() - 1, second);
        assertSame(first, old);
        assertSame(second, CraftingManager.REGISTRY.getObject(new ResourceLocation("lcwt", "first")));
        assertTrue(second.getRegistryName().equals(new ResourceLocation("lcwt", "first")));

        list.remove(list.size() - 1);
        assertNull(CraftingManager.REGISTRY.getObject(new ResourceLocation("lcwt", "first")));
    }

    /** A mod that keeps the index of a recipe finds it there again after another recipe was replaced, as in the old game's list. */
    @Test
    void aReplacedRecipeKeepsThePlacesOfTheOthers() {
        Dummy a = new Dummy(), b = new Dummy(), c = new Dummy(), other = new Dummy();
        List<IRecipe> list = Redirects1112.getRecipeList(null);
        int at = list.size();
        for (Dummy d : List.of(a, b, c)) {
            d.setRegistryName(new ResourceLocation("lcwt", "place_" + list.size())); // a mod's name, as in its own registration
            list.add(d);
        }
        list.set(at, other);
        list.set(at + 1, b); // the same recipe again
        List<IRecipe> next = Redirects1112.getRecipeList(null);
        assertSame(other, next.get(at));
        assertSame(b, next.get(at + 1));
        assertSame(c, next.get(at + 2));
        for (int i = 0; i < 3; i++) next.remove(at);
    }

    private static Dummy named(String name) {
        Dummy d = new Dummy();
        d.setRegistryName(new ResourceLocation("lcwt", name));
        return d;
    }

    /** The list of 1.8.9 to 1.11.2 was one object: a mod keeps it, registers another way and goes on with the kept one. */
    @Test
    void aKeptListShowsAndTakesWhatIsRegisteredAnotherWay() {
        List<IRecipe> kept = Redirects1112.getRecipeList(null);
        assertSame(kept, Redirects1112.getRecipeList(null));
        IRecipe game = kept.get(0);
        assertTrue(game.getRecipeOutput().isEmpty(), "the game's own recipes stand in front, also before a world runs");
        int at = kept.size();
        Dummy a = named("kept_a"), b = named("kept_b"), c = named("kept_c"), d = named("kept_d");
        Redirects1112.addRecipe(a);
        assertSame(a, kept.get(kept.size() - 1));
        Redirects1112.addRecipe(b);
        kept.add(c);
        assertSame(c, kept.get(at + 2));
        kept.add(at, d);
        assertSame(d, kept.get(at));
        assertSame(c, kept.get(kept.size() - 1));
        Dummy e = named("kept_e");
        Redirects1112.addRecipe(e);
        assertSame(d, kept.get(at), "a place given by the mod stays after a refresh");
        assertSame(e, kept.get(at + 4));
        org.junit.jupiter.api.Assertions.assertThrows(java.util.ConcurrentModificationException.class, () -> {
            int n = 0;
            for (IRecipe r : kept) Redirects1112.addRecipe(named("walk_" + n++));
        });
        for (var it = kept.iterator(); it.hasNext();) if (it.next() instanceof Dummy) it.remove();
        assertSame(game, kept.get(0));
        org.junit.jupiter.api.Assertions.assertFalse(CraftingManager.REGISTRY.containsKey(new ResourceLocation("lcwt", "kept_a")));
    }
}
