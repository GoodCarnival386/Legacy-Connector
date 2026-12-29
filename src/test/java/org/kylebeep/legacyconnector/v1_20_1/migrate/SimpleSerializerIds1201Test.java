package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    /** A client whose factory has no answer (null, or it throws) takes the recipe of the server in the same game; the next recipe of the packet is read as it was sent. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void checkFailing(java.util.function.Function<Map<ResourceLocation, CraftingRecipe>, RecipeSerializer> make, boolean thrown) {
        var recipes = recipes();
        CraftingRecipe made = recipes.get(ID);
        RecipeSerializer serializer = make.apply(new HashMap<>(recipes) {
            @Override
            public CraftingRecipe get(Object id) {
                if (thrown && !containsKey(id)) throw new IllegalStateException("no recipe " + id);
                return super.get(id);
            }
        });
        var other = ResourceLocation.parse("ids:unknown_there");
        var known = new FireworkRocketRecipe(CraftingBookCategory.MISC);
        RecipeCompat.rememberId(known, other);
        RecipeCompat.rememberId(made, ID);
        var buffer = new RegistryFriendlyByteBuf(io.netty.buffer.Unpooled.buffer(), RegistryAccess.EMPTY, net.neoforged.neoforge.network.connection.ConnectionType.OTHER);
        LocalRecipes1201.localForTests = true;
        try {
            serializer.streamCodec().encode(buffer, known);
            serializer.streamCodec().encode(buffer, made);
            assertSame(known, serializer.streamCodec().decode(buffer));
            assertSame(made, serializer.streamCodec().decode(buffer));
            assertEquals(0, buffer.readableBytes());
        } finally {
            LocalRecipes1201.localForTests = null;
            LocalRecipes1201.clear();
        }
        // the file: this recipe alone is left out, quietly when the factory answered null
        var file = RecipeCompat.parsingRecipeFile(other, () -> serializer.codec().codec().parse(JsonOps.INSTANCE, new JsonObject()));
        assertTrue(file.error().isPresent());
        assertEquals(!thrown, RecipeCompat.answeredNoRecipe(file));
        assertSame(made, RecipeCompat.parsingRecipeFile(ID, () -> serializer.codec().codec().parse(JsonOps.INSTANCE, new JsonObject())).getOrThrow());
    }

    @Test
    void aFactoryWithoutAnAnswerCostsOneRecipe() {
        for (boolean thrown : new boolean[] {false, true}) {
            checkFailing(recipes -> new LegacySimpleRecipeSerializer1192<>(recipes::get), thrown);
            checkFailing(recipes -> RoundCompat.newCraftingSerializer((id, category) -> recipes.get(id)), thrown);
        }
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

    /** A mod's serializer around this one writes or reads one side by hand as 1.20.1 did (the category alone), and hands on the id it knows. */
    @Test
    void aModThatCallsTheSerializerItselfGetsTheOldForm() {
        var asked = new java.util.ArrayList<Object>();
        RecipeSerializer<?> serializer = RoundCompat.newCraftingSerializer((id, category) -> {
            asked.add(id);
            asked.add(category);
            return new FireworkRocketRecipe(category);
        });
        var buffer = new net.minecraft.network.FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
        RecipeCompat.toNetwork(serializer, buffer, new FireworkRocketRecipe(CraftingBookCategory.REDSTONE));
        assertEquals(CraftingBookCategory.REDSTONE, buffer.readEnum(CraftingBookCategory.class));
        assertEquals(0, buffer.readableBytes(), "nothing but the category");
        buffer.writeEnum(CraftingBookCategory.EQUIPMENT);
        var read = (CraftingRecipe) RecipeCompat.fromNetwork(serializer, ID, buffer);
        assertEquals(CraftingBookCategory.EQUIPMENT, read.category());
        assertEquals(java.util.List.of(ID, CraftingBookCategory.EQUIPMENT), asked);
        assertEquals(0, buffer.readableBytes());
    }
}
