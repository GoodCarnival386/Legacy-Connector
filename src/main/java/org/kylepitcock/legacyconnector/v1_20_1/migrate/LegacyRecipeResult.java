package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import com.google.gson.JsonObject;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;

/**
 * Stands in for the recipe outputs of 1.20.1's vanilla recipe builders ({@code ShapedRecipeBuilder.Result}, {@code ShapelessRecipeBuilder.Result},
 * {@code SimpleCookingRecipeBuilder.Result}, {@code SingleItemRecipeBuilder.Result}, the smithing builders' results): what
 * {@code builder.save(Consumer<FinishedRecipe>)} handed to its consumer. 1.21.1's builders save to a {@code RecipeOutput} instead; the layer saves them
 * to one that keeps the built recipe and its unlock advancement here ({@link RecipeBuilders1201}). Mods build recipes this way at run time and write
 * them into a data pack they fill themselves (a dynamic pack of recipes for every wood type), reading {@link #serializeRecipe()} and
 * {@link #serializeAdvancement()}.
 *
 * <p>The JSON is the recipe as 1.21.1 encodes it ({@code Recipe.CODEC}): the 1.21.1 game reads it unchanged, and the layer's recipe conversion of a mod's
 * own pack leaves a recipe already in that shape alone.
 */
public final class LegacyRecipeResult implements LegacyFinishedRecipe {
    private final ResourceLocation id;
    private final JsonObject recipe;
    private final RecipeSerializer<?> serializer;
    @Nullable
    private final ResourceLocation advancementId;
    @Nullable
    private final JsonObject advancement;

    public LegacyRecipeResult(ResourceLocation id, JsonObject recipe, RecipeSerializer<?> serializer, @Nullable ResourceLocation advancementId,
            @Nullable JsonObject advancement) {
        this.id = id;
        this.recipe = recipe;
        this.serializer = serializer;
        this.advancementId = advancementId;
        this.advancement = advancement;
    }

    @Override
    public JsonObject serializeRecipe() {
        return recipe.deepCopy();
    }

    /** The recipe's own fields, without its {@code type} (1.20.1's {@code serializeRecipeData}: a wrapper adds the type itself). */
    @Override
    public void serializeRecipeData(JsonObject json) {
        for (Map.Entry<String, com.google.gson.JsonElement> e : recipe.entrySet()) {
            if (!e.getKey().equals("type")) json.add(e.getKey(), e.getValue().deepCopy());
        }
    }

    @Override
    public ResourceLocation id() {
        return id;
    }

    @Override
    public RecipeSerializer<?> getType() {
        return serializer;
    }

    @Override
    @Nullable
    public JsonObject serializeAdvancement() {
        return advancement == null ? null : advancement.deepCopy();
    }

    @Override
    @Nullable
    public ResourceLocation getAdvancementId() {
        return advancementId;
    }
}
