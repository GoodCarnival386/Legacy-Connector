package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.Ingredient;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Recipes that legacy mods add to the list of another mod's crafting table become data of the native table. */
class TableRecipes1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static final Map<ResourceLocation, RecipeBridge1122.TableRecipe> REGISTERED = new LinkedHashMap<>();
    private static final RecipeBridge1122.Table TABLE = new RecipeBridge1122.Table("tabletest:shaped", "tabletest:shapeless", "big", Map.of("tier", 4), () -> REGISTERED);

    private static RecipeBridge1122.TableRecipe shaped() {
        Ingredient stick = Ingredient.fromItem(Items.STICK), diamond = Ingredient.fromItem(Items.DIAMOND);
        return new RecipeBridge1122.TableRecipe(new Object(), 4, 2, List.of(stick, Ingredient.EMPTY, stick, diamond, diamond, stick, stick, stick), new ItemStack(Items.DIAMOND, 2));
    }

    @Test
    void aPatternKeepsItsSizeAndTheTablesNumbers() {
        var json = RecipeBridge1122.tableJson(TABLE, shaped());
        assertEquals("tabletest:shaped", json.get("type").getAsString());
        assertEquals(4, json.get("tier").getAsInt());
        assertEquals(JsonParser.parseString("['A AB','BAAA']"), json.get("pattern"));
        assertEquals("minecraft:stick", json.getAsJsonObject("key").getAsJsonObject("A").get("item").getAsString());
        assertEquals("minecraft:diamond", json.getAsJsonObject("result").get("id").getAsString());
        assertEquals(2, json.getAsJsonObject("result").get("count").getAsInt());
    }

    @Test
    void withoutAShapeItIsAList() {
        var recipe = new RecipeBridge1122.TableRecipe(new Object(), 0, 0, List.of(Ingredient.fromItem(Items.STICK)), new ItemStack(Items.DIAMOND));
        var json = RecipeBridge1122.tableJson(TABLE, recipe);
        assertEquals("tabletest:shapeless", json.get("type").getAsString());
        assertEquals(1, json.getAsJsonArray("ingredients").size());
        assertNull(RecipeBridge1122.tableJson(TABLE, new RecipeBridge1122.TableRecipe(new Object(), 0, 0, List.of(), new ItemStack(Items.DIAMOND))),
                "a recipe that names no ingredients would be free");
    }

    @Test
    void theRecipeIsInThePackAndALaterOneAsksForAReload() {
        RecipeBridge1122.addTable(TABLE);
        REGISTERED.put(new ResourceLocation("tabletest", "Panel/Big"), shaped());
        Map<String, Supplier<byte[]>> pack = new HashMap<>();
        RecipeBridge1122.generate(pack);
        var file = pack.get("data/tabletest/recipe/panel_big_big_code.json");
        assertTrue(file != null, String.valueOf(pack.keySet().stream().filter(k -> k.contains("tabletest")).toList()));
        assertTrue(new String(file.get(), StandardCharsets.UTF_8).contains("tabletest:shaped"));
        assertTrue(RecipeBridge1122.isGenerated(TABLE, net.minecraft.resources.ResourceLocation.parse("tabletest:panel_big_big_code")));
        assertFalse(RecipeBridge1122.isGenerated(TABLE, net.minecraft.resources.ResourceLocation.parse("tabletest:panel_big")));
        assertFalse(RecipeBridge1122.changedSinceGenerate());
        REGISTERED.put(new ResourceLocation("tabletest", "late"), shaped());
        assertTrue(RecipeBridge1122.changedSinceGenerate());
        REGISTERED.clear();
    }
}
