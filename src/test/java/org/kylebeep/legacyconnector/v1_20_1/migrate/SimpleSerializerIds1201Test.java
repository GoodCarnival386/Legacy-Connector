package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.FireworkRocketRecipe;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_19_2.migrate.LegacySimpleRecipeSerializer1192;

/** A serializer made of a factory alone gives it the recipe's id, from the file and on the other side of the packet: a mod's factory may look its recipe up by it. */
class SimpleSerializerIds1201Test {
    private static final ResourceLocation ID = ResourceLocation.parse("ids:third");

    @BeforeAll
    static void boot() throws ReflectiveOperationException {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void check(RecipeSerializer serializer, Map<ResourceLocation, CraftingRecipe> recipes) {
        CraftingRecipe made = recipes.get(ID);
        assertSame(made, RecipeCompat.parsingRecipe(ID, () -> serializer.codec().codec().parse(JsonOps.INSTANCE, new JsonObject()).getOrThrow()));
        RecipeCompat.rememberId(made, ID);
        var buffer = new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), RegistryAccess.EMPTY, net.neoforged.neoforge.network.connection.ConnectionType.OTHER);
        serializer.streamCodec().encode(buffer, made);
        assertSame(made, serializer.streamCodec().decode(buffer));
        assertEquals(0, buffer.readableBytes());
    }

    private static Map<ResourceLocation, CraftingRecipe> recipes() {
        var recipes = new HashMap<ResourceLocation, CraftingRecipe>();
        recipes.put(ID, new FireworkRocketRecipe(CraftingBookCategory.MISC));
        return recipes;
    }

    @Test
    void theSerializerOfOneNineteenTwoAndOlder() {
        var recipes = recipes();
        check(new LegacySimpleRecipeSerializer1192<>(recipes::get), recipes);
    }

    @Test
    void theSerializerOfOneTwenty() {
        var recipes = recipes();
        check(RoundCompat.newCraftingSerializer((id, category) -> recipes.get(id)), recipes);
    }
}
