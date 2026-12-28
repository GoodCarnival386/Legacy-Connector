package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_20_1.net.minecraftforge.common.crafting.ConditionalRecipe;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.conditions.FalseCondition;
import net.neoforged.neoforge.common.conditions.TrueCondition;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A conditional recipe a mod builds at run time is one recipe under the id it is built with, its conditions with it. */
class ConditionalRecipes1201Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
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
        ConditionalRecipe.builder().addCondition(FalseCondition.INSTANCE).addCondition(TrueCondition.INSTANCE).addRecipe(new Named("a"))
                .addCondition(TrueCondition.INSTANCE).addRecipe(consumer -> consumer.accept(new Named("b"))).build(built::add, "outer", "both");
        assertEquals(1, built.size());
        assertEquals(ResourceLocation.parse("outer:both"), built.getFirst().getId());
        JsonObject json = built.getFirst().serializeRecipe();
        assertEquals("forge:conditional", json.get("type").getAsString());
        var choices = json.getAsJsonArray("recipes");
        assertEquals(2, choices.size());
        var first = choices.get(0).getAsJsonObject();
        assertEquals(2, first.getAsJsonArray("conditions").size()); // what each says needs the registry of conditions, which no unit test has
        assertEquals("a", first.getAsJsonObject("recipe").get("group").getAsString());
        assertEquals(1, choices.get(1).getAsJsonObject().getAsJsonArray("conditions").size());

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
        var builder = ConditionalRecipe.builder().addCondition(TrueCondition.INSTANCE).addRecipe(new Named("a"));
        assertThrows(IllegalStateException.class, () -> builder.addRecipe(new Named("b")));
    }
}
