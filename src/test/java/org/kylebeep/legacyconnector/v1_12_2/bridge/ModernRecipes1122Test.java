package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.net.minecraft.client.multiplayer.WorldClient;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.core.WorldStateReset;

class ModernRecipes1122Test {
    @Test
    void theStableRecipeFacadeForgetsItsPreviousMatch() throws Exception {
        GameForTests.boot();
        var recipe = ModernRecipes1122.listed();
        var world = ModernRecipes1122.class.getDeclaredField("world");
        var result = ModernRecipes1122.class.getDeclaredField("result");
        world.setAccessible(true);
        result.setAccessible(true);
        for (Runnable reset : new Runnable[] {WorldStateReset::serverStopped, WorldStateReset::clientLoggedOut}) {
            world.set(recipe, Allocated.of(WorldClient.class));
            result.set(recipe, new ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Items.STICK));
            reset.run();
            assertNull(world.get(recipe));
            assertTrue(recipe.getRecipeOutput().isEmpty());
            assertSame(recipe, ModernRecipes1122.listed());
        }
    }
}