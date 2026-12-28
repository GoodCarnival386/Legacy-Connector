package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_20_1.net.minecraftforge.common.crafting.ConditionalRecipe;
import legacyconnector.v1_20_1.net.minecraftforge.common.crafting.CraftingHelper;
import legacyconnector.v1_20_1.net.minecraftforge.common.crafting.conditions.IConditionSerializer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.conditions.ICondition;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A conditional recipe a mod builds at run time is one recipe under the id it is built with, its conditions with it. */
class ConditionalRecipes1201Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        CraftingHelper.register(new IConditionSerializer<Flag>() {
            @Override
            public void write(JsonObject json, Flag value) {
                json.addProperty("flag", value.name());
            }

            @Override
            public Flag read(JsonObject json) {
                return new Flag(json.get("flag").getAsString());
            }

            @Override
            public ResourceLocation getID() {
                return Flag.ID;
            }
        });
    }

    /** A mod's own condition, which its own serializer writes (NeoForge's need its registry, which no unit test has). */
    private record Flag(String name) implements ICondition {
        private static final ResourceLocation ID = ResourceLocation.parse("lctest:choice");

        public ResourceLocation getID() {
            return ID;
        }

        @Override
        public boolean test(IContext context) {
            return true;
        }

        @Override
        public com.mojang.serialization.MapCodec<? extends ICondition> codec() {
            return CraftingHelper.conditionCodecOf(ID);
        }
    }

    private record Named(String name) implements LegacyFinishedRecipe {
        @Override
        public JsonObject serializeRecipe() {
            JsonObject json = new JsonObject();
            json.addProperty("type", "minecraft:crafting_shapeless");
            json.addProperty("group", name);
            return json;
        }

        @Override
        public ResourceLocation id() {
            return ResourceLocation.parse("inner:" + name);
        }
    }

    @Test
    void oneRecipeWithItsChoices() {
        List<LegacyFinishedRecipe> built = new ArrayList<>();
        ConditionalRecipe.builder().addCondition(new Flag("x")).addCondition(new Flag("y")).addRecipe(new Named("a"))
                .addCondition(new Flag("z")).addRecipe(consumer -> consumer.accept(new Named("b"))).build(built::add, "outer", "both");
        assertEquals(1, built.size());
        assertEquals(ResourceLocation.parse("outer:both"), built.getFirst().getId());
        JsonObject json = built.getFirst().serializeRecipe();
        assertEquals("forge:conditional", json.get("type").getAsString());
        var choices = json.getAsJsonArray("recipes");
        assertEquals(2, choices.size());
        var first = choices.get(0).getAsJsonObject();
        assertEquals("[{\"flag\":\"x\",\"type\":\"lctest:choice\"},{\"flag\":\"y\",\"type\":\"lctest:choice\"}]", first.getAsJsonArray("conditions").toString());
        assertEquals("a", first.getAsJsonObject("recipe").get("group").getAsString());
        assertEquals("[{\"flag\":\"z\",\"type\":\"lctest:choice\"}]", choices.get(1).getAsJsonObject().getAsJsonArray("conditions").toString());

        LegacyFinishedRecipe of = built.getFirst();
        LegacyFinishedRecipe around = new LegacyFinishedRecipe() {
            @Override
            public void serializeRecipeData(JsonObject into) {
                of.serializeRecipeData(into);
            }

            @Override
            public net.minecraft.world.item.crafting.RecipeSerializer<?> getType() {
                return of.getType();
            }
        };
        assertEquals(json, around.serializeRecipe(), "a mod's own recipe around it says the same");
    }

    @Test
    void aRecipeNeedsAConditionOfItsOwn() {
        var builder = ConditionalRecipe.builder().addCondition(new Flag("x")).addRecipe(new Named("a"));
        assertThrows(IllegalStateException.class, () -> builder.addRecipe(new Named("b")));
    }
}
