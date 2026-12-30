package org.kylebeep.legacyconnector.core.recipe;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.item.crafting.FurnaceRecipes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.RunningGame;

/** A client keeps one recipe manager for its connection; when the server reloads, that manager gets new recipes. */
class RecipesOfAReloadedServerTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static List<RecipeHolder<?>> smelting(Item from, Item to) {
        return List.of(new RecipeHolder<>(ResourceLocation.fromNamespaceAndPath("test", "smelted"),
                new SmeltingRecipe("", CookingBookCategory.MISC, Ingredient.of(from), new net.minecraft.world.item.ItemStack(to), 0.1F, 200)));
    }

    private static Item smelted(Item from) {
        ItemStack out = FurnaceRecipes.smelting().getSmeltingResult(ItemStack.mcc$wrap(new net.minecraft.world.item.ItemStack(from)));
        return out == null ? null : ItemStack.mcc$toModern(out).getItem();
    }

    @Test
    void aFurnaceQuestionOnTheClientFollowsTheServersReload() throws Exception {
        var manager = new RecipeManager(net.minecraft.core.RegistryAccess.EMPTY);
        var connection = Allocated.of(ClientPacketListener.class);
        Allocated.set(connection, ClientPacketListener.class, "recipeManager", manager);
        var level = Allocated.of(ClientLevel.class);
        Allocated.set(level, ClientLevel.class, "connection", connection);
        try (var game = new RunningGame()) {
            Allocated.set(game.minecraft, Minecraft.class, "level", level);
            manager.replaceRecipes(smelting(Items.AMETHYST_SHARD, Items.DIAMOND));
            assertEquals(Items.DIAMOND, smelted(Items.AMETHYST_SHARD));
            assertNull(smelted(Items.HONEYCOMB));

            manager.replaceRecipes(smelting(Items.HONEYCOMB, Items.EMERALD)); // the packet after a /reload
            assertNull(smelted(Items.AMETHYST_SHARD), "the recipe is gone");
            assertEquals(Items.EMERALD, smelted(Items.HONEYCOMB), "none before, one now");
        }
    }
}
