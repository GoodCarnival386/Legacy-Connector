package org.kylebeep.legacyconnector.v1_15_2.migrate;

import net.minecraft.client.ClientRecipeBook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;

/** The client's recipe book of 1.13 to 1.15.2, which knew the recipe manager. */
public final class RecipeBook1152 {
    private RecipeBook1152() {}

    /** {@code book.setupCollections()}: the collections made anew from the manager's recipes, as the game does when the server sends them. */
    public static void setupCollections(ClientRecipeBook book) {
        ClientPacketListener connection = Minecraft.getInstance().getConnection();
        if (connection != null) book.setupCollections(connection.getRecipeManager().getOrderedRecipes(), connection.registryAccess());
    }
}
