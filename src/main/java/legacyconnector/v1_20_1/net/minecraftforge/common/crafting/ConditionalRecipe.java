package legacyconnector.v1_20_1.net.minecraftforge.common.crafting;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.conditions.ICondition;
import org.kylebeep.legacyconnector.v1_20_1.migrate.LegacyFinishedRecipe;

/**
 * Forge 1.20.1's conditional recipe wrapper as a builder makes one ({@code ConditionalRecipe.builder().addCondition(..).addRecipe(..).build(consumer, id)}):
 * mods build them at run time too, for the packs they make up while the game loads (Moonlight's), and read them back as JSON. 1.21.1 puts conditions on
 * the recipe itself; the layer turns the wrapper's file into that where it is read ({@code DataConverter1201}, {@code PackPaths1201}).
 */
public final class ConditionalRecipe {
    private ConditionalRecipe() {
    }

    /**
     * Forge 1.20.1's serializer of the conditional wrapper ({@code {"type": "forge:conditional", "recipes": [...]}}). 1.21.1 puts conditions on the recipe
     * itself and has no wrapper, so a mod that still routes a wrapper through it (decoding, not registering) gets a clear failure instead of a link error:
     * the datapack loader skips the recipe and logs the message.
     */
    public static final net.minecraft.world.item.crafting.RecipeSerializer<net.minecraft.world.item.crafting.Recipe<?>> SERIALZIER = new Serializer();

    private static final class Serializer implements net.minecraft.world.item.crafting.RecipeSerializer<net.minecraft.world.item.crafting.Recipe<?>> {
        private static final String MESSAGE = "forge:conditional recipes are not supported on 1.21.1: put the conditions on the recipe itself";
        private static final com.mojang.serialization.MapCodec<net.minecraft.world.item.crafting.Recipe<?>> CODEC = com.mojang.serialization.MapCodec.assumeMapUnsafe(
                com.mojang.serialization.Codec.of(com.mojang.serialization.Encoder.<net.minecraft.world.item.crafting.Recipe<?>>error(MESSAGE),
                        com.mojang.serialization.Decoder.<net.minecraft.world.item.crafting.Recipe<?>>error(MESSAGE)));
        private static final net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, net.minecraft.world.item.crafting.Recipe<?>> STREAM =
                net.minecraft.network.codec.StreamCodec.of((buf, recipe) -> {
                    throw new UnsupportedOperationException(MESSAGE);
                }, buf -> {
                    throw new UnsupportedOperationException(MESSAGE);
                });

        @Override
        public com.mojang.serialization.MapCodec<net.minecraft.world.item.crafting.Recipe<?>> codec() {
            return CODEC;
        }

        @Override
        public net.minecraft.network.codec.StreamCodec<net.minecraft.network.RegistryFriendlyByteBuf, net.minecraft.world.item.crafting.Recipe<?>> streamCodec() {
            return STREAM;
        }
    }

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        /** Those of each recipe. */
        private final List<ICondition[]> conditions = new ArrayList<>();
        private final List<LegacyFinishedRecipe> recipes = new ArrayList<>();
        /** Those of the next one. */
        private final List<ICondition> currentConditions = new ArrayList<>();

        public Builder addCondition(ICondition condition) {
            currentConditions.add(condition);
            return this;
        }

        public Builder addRecipe(LegacyFinishedRecipe recipe) {
            if (currentConditions.isEmpty()) throw new IllegalStateException("Can not add a recipe with no conditions.");
            conditions.add(currentConditions.toArray(ICondition[]::new));
            recipes.add(recipe);
            currentConditions.clear();
            return this;
        }

        public Builder addRecipe(Consumer<Consumer<LegacyFinishedRecipe>> callable) {
            callable.accept(this::addRecipe);
            return this;
        }

        public Builder setAdvancement(String namespace, String path, Object advancement) {
            return this;
        }

        public Builder setAdvancement(Object advancement) {
            return this;
        }

        /** Advancements of generated recipes are not written (1.21.1 recipes carry no advancement of their own; the recipe book unlocks through the recipe's ingredients). */
        public Builder generateAdvancement() {
            return this;
        }

        public Builder generateAdvancement(ResourceLocation id) {
            return this;
        }

        public void build(Consumer<LegacyFinishedRecipe> consumer, String namespace, String path) {
            build(consumer, ResourceLocation.fromNamespaceAndPath(namespace, path));
        }

        public void build(Consumer<LegacyFinishedRecipe> consumer, ResourceLocation id) {
            if (!recipes.isEmpty()) consumer.accept(new Finished(id, List.copyOf(conditions), List.copyOf(recipes)));
        }
    }

    /** One recipe under the id it was built with: the first of its recipes whose conditions hold. */
    private record Finished(ResourceLocation id, List<ICondition[]> conditions, List<LegacyFinishedRecipe> recipes) implements LegacyFinishedRecipe {
        @Override
        public JsonObject serializeRecipe() {
            JsonObject json = new JsonObject();
            json.addProperty("type", "forge:conditional"); // the serializer is in no registry of 1.21.1
            serializeRecipeData(json);
            return json;
        }

        @Override
        public void serializeRecipeData(JsonObject json) {
            JsonArray choices = new JsonArray();
            for (int i = 0; i < recipes.size(); i++) {
                JsonObject choice = new JsonObject();
                choice.add("conditions", CraftingHelper.serialize(conditions.get(i)));
                choice.add("recipe", recipes.get(i).serializeRecipe());
                choices.add(choice);
            }
            json.add("recipes", choices);
        }

        @Override
        public net.minecraft.world.item.crafting.RecipeSerializer<?> getType() {
            return SERIALZIER;
        }
    }
}
