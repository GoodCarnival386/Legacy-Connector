package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.inventory.InventoryCrafting;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.CraftingManager;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.IRecipe;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.Ingredient;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.ShapedRecipes;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.ShapelessRecipes;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.oredict.OreDictionary;
import legacyconnector.v1_12_2.net.minecraftforge.oredict.OreIngredient;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;
import testmod1122.OwnWoodRecipes1122;

/** The recipe registry holds the game's recipes as in 1.12.2, and what mods do to them there reaches the game. */
class GameRecipes1122Test {
    private static final Registries1122.Reg<IRecipe> RECIPES = Registries1122.RECIPES;
    private static Item swampPlanks;
    private final Map<String, IRecipe> touched = new LinkedHashMap<>();

    @BeforeAll
    static void bootstrap() {
        GameForTests.boot();
        swampPlanks = new Item();
        swampPlanks.setRegistryName(new ResourceLocation("gamerecipes", "swamp_planks"));
        OreDictionary.registerOre("plankWood", new ItemStack(swampPlanks));
    }

    @AfterAll
    @SuppressWarnings("unchecked")
    static void forgetThePlanks() throws ReflectiveOperationException {
        var field = OreDictionary.class.getDeclaredField("idToStack");
        field.setAccessible(true);
        for (var list : (List<NonNullList<ItemStack>>) field.get(null)) list.removeIf(s -> s.getItem() == swampPlanks);
    }

    /** The game's entry of that name, put back after the test. */
    private IRecipe game(String name) {
        IRecipe r = RECIPES.getValue(new ResourceLocation("minecraft", name));
        assertNotNull(r, name);
        assertTrue(GameRecipes1122.isGame(r), name);
        touched.put(name, r);
        return r;
    }

    @AfterEach
    void putBack() {
        touched.forEach((name, r) -> {
            if (RECIPES.getValue(new ResourceLocation("minecraft", name)) == r) return;
            RECIPES.remove(new ResourceLocation("minecraft", name));
            RECIPES.registerVanilla(r);
        });
    }

    private static InventoryCrafting grid(ItemStack... rows) {
        var inv = new InventoryCrafting(null, 3, 3);
        for (int i = 0; i < rows.length; i++) inv.mcc$fill(i, rows[i]);
        return inv;
    }

    /** Two of the item, one above the other. */
    private static InventoryCrafting column(ItemStack stack) {
        return grid(stack, ItemStack.EMPTY, ItemStack.EMPTY, stack.copy());
    }

    private static ItemStack planks(int meta) {
        return new ItemStack(Blocks.PLANKS, 1, meta);
    }

    private static Map<String, Supplier<byte[]>> written() {
        Map<String, Supplier<byte[]>> out = new LinkedHashMap<>();
        GameRecipes1122.generate(out);
        return out;
    }

    private static JsonObject json(Supplier<byte[]> bytes) {
        return JsonParser.parseString(new String(bytes.get(), StandardCharsets.UTF_8)).getAsJsonObject();
    }

    @Test
    void everyRecipeOf1122IsThereUnderItsNameWithItemsOf1122() {
        List<String> wrong = new ArrayList<>();
        int ordinary = 0;
        for (String[] row : GameRecipes1122.names()) {
            String name = row[0].replace("*", "");
            IRecipe r = RECIPES.getValue(new ResourceLocation("minecraft", name));
            if (r == null || !GameRecipes1122.isGame(r)) {
                wrong.add(name + " is missing");
                continue;
            }
            assertEquals(row[0].startsWith("*"), r.isDynamic(), name);
            if (r.isDynamic()) continue;
            ordinary++;
            assertTrue(r.getClass() == ShapedRecipes.class || r.getClass() == ShapelessRecipes.class, name);
            if (!GameRecipes1122.in1122(r.getRecipeOutput())) wrong.add(name + " makes " + r.getRecipeOutput().getItem().getRegistryName());
            for (Ingredient ing : r.getIngredients()) {
                if (ing == Ingredient.EMPTY || ing instanceof OreIngredient) continue;
                for (ItemStack s : ing.getMatchingStacks()) if (!GameRecipes1122.in1122(s)) wrong.add(name + " takes " + s.getItem().getRegistryName());
            }
        }
        assertEquals(List.of(), wrong);
        assertEquals(432, ordinary);
        assertEquals(0, GameRecipes1122.removed());
    }

    @Test
    void ingredientsAreOreNamesWhereForgeMadeThemSo() {
        assertEquals("plankWood", ((OreIngredient) game("stick").getIngredients().get(0)).mcc$ore());
        assertEquals("plankWood", ((OreIngredient) game("chest").getIngredients().get(0)).mcc$ore());
        assertEquals("cobblestone", ((OreIngredient) game("furnace").getIngredients().get(0)).mcc$ore());
        assertEquals("ingotIron", ((OreIngredient) game("bucket").getIngredients().get(0)).mcc$ore());
        assertEquals("dyeRed", ((OreIngredient) game("red_bed_from_white_bed").getIngredients().stream()
                .filter(OreIngredient.class::isInstance).findFirst().orElseThrow()).mcc$ore());
        // Forge left these outputs alone
        for (String name : List.of("fence", "boat", "wooden_door", "oak_stairs", "cookie", "stone_slab", "stonebrick")) {
            for (Ingredient ing : game(name).getIngredients()) assertFalse(ing instanceof OreIngredient, name);
        }
    }

    @Test
    void anOreRegisteredLaterIsListed() {
        String ore = "gameRecipesTestOre";
        var ing = new OreIngredient(ore);
        assertEquals(0, ing.getMatchingStacks().length);
        OreDictionary.registerOre(ore, new ItemStack(Items.APPLE));
        assertEquals(1, ing.getMatchingStacks().length);
        assertTrue(ing.apply(new ItemStack(Items.APPLE)));
        assertFalse(ing.apply(ItemStack.EMPTY));
    }

    @Test
    void ofTheGamesOwnItemsARecipeTakesWhatTheGamesRecipeTakesNow() {
        var stick = game("stick");
        for (int meta = 0; meta < 6; meta++) assertTrue(stick.matches(column(planks(meta)), null), "planks " + meta);
        assertTrue(stick.matches(column(Stacks1122.fromModern(new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.CHERRY_PLANKS))), null));
        assertTrue(stick.matches(column(new ItemStack(swampPlanks)), null), "another mod's planks, by their ore name");
        var button = game("wooden_button");
        assertTrue(button.matches(grid(planks(0)), null));
        assertFalse(button.matches(grid(planks(1)), null), "spruce planks have their own button now");
        assertTrue(button.matches(grid(new ItemStack(swampPlanks)), null));
    }

    @Test
    void aModsRecipeUnderTheNameTakesTheGamesPlace() {
        var stick = game("stick");
        int id = RECIPES.getID(stick);
        var cells = NonNullList.<Ingredient>create();
        for (int i = 0; i < 2; i++) cells.add(Ingredient.fromStacks(new ItemStack(swampPlanks)));
        var own = new ShapedRecipes("", 1, 2, cells, new ItemStack(Items.APPLE, 4));
        own.setRegistryName(new ResourceLocation("gamerecipes", "swamp_stick"));
        RECIPES.register(own);
        try {
            List<IRecipe> replaced = OwnWoodRecipes1122.yieldTo(own, RECIPES);
            assertTrue(replaced.contains(stick));
            for (IRecipe r : replaced) touched.put(r.getRegistryName().getPath(), r);
            IRecipe now = RECIPES.getValue(new ResourceLocation("minecraft", "stick"));
            assertTrue(now instanceof OwnWoodRecipes1122.Yielding);
            assertEquals(id, RECIPES.getID(now));
            // the grid of the mod's planks is the mod's recipe, the game's planks still make sticks
            assertSame(own, CraftingManager.findMatchingRecipe(column(new ItemStack(swampPlanks)), null));
            assertSame(now, CraftingManager.findMatchingRecipe(column(planks(1)), null));

            var file = json(written().get("data/minecraft/recipe/stick.json"));
            assertEquals("legacyconnector:legacy_shaped_1122", file.get("type").getAsString());
            assertEquals("minecraft:stick", file.get("legacy").getAsString());
            assertEquals(2, file.getAsJsonArray("pattern").size());
            assertEquals("minecraft:stick", file.getAsJsonObject("result").get("id").getAsString());
            Map<String, Supplier<byte[]>> others = new LinkedHashMap<>();
            RecipeBridge1122.generate(others);
            assertFalse(others.containsKey("data/minecraft/recipe/stick_code.json"), "not a second time beside it");
        } finally {
            RECIPES.remove(own.getRegistryName());
        }
    }

    @Test
    void aPlainRecipeInTheGamesPlaceIsWrittenUnderThePresentName() {
        game("speckled_melon");
        var cells = NonNullList.<Ingredient>create();
        cells.add(Ingredient.fromStacks(new ItemStack(Items.APPLE)));
        var own = new ShapelessRecipes("", new ItemStack(Items.SPECKLED_MELON), cells);
        own.setRegistryName(new ResourceLocation("minecraft", "speckled_melon"));
        RECIPES.register(own);
        assertSame(own, RECIPES.getValue(new ResourceLocation("minecraft", "speckled_melon")));
        var file = json(written().get("data/minecraft/recipe/glistering_melon_slice.json"));
        assertEquals("minecraft:crafting_shapeless", file.get("type").getAsString());
    }

    @Test
    void aRecipeAModTakesOutLeavesTheGame() {
        game("golden_rail");
        Map<String, Supplier<byte[]>> before = written();
        assertFalse(before.containsKey("data/minecraft/recipe/powered_rail.json"));
        RecipeBridge1122.generate(new LinkedHashMap<>());
        assertFalse(RecipeBridge1122.changedSinceGenerate());
        RECIPES.remove(new ResourceLocation("minecraft", "golden_rail"));
        assertTrue(RecipeBridge1122.changedSinceGenerate());
        assertTrue(json(written().get("data/minecraft/recipe/powered_rail.json")).has("neoforge:conditions"));
        assertNull(RECIPES.getValue(new ResourceLocation("minecraft", "golden_rail")));
    }

    @Test
    void theGamesIngredientInAModsRecipeKeepsTheTag() {
        var cells = NonNullList.<Ingredient>create();
        cells.add(game("stick").getIngredients().get(0));
        var own = new ShapelessRecipes("", new ItemStack(Items.APPLE), cells);
        own.setRegistryName(new ResourceLocation("gamerecipes", "borrowed"));
        RECIPES.register(own);
        try {
            Map<String, Supplier<byte[]>> out = new LinkedHashMap<>();
            RecipeBridge1122.generate(out);
            var parts = json(out.get("data/gamerecipes/recipe/borrowed_code.json")).getAsJsonArray("ingredients").get(0).toString();
            assertTrue(parts.contains("\"minecraft:planks\""), parts);
        } finally {
            RECIPES.remove(own.getRegistryName());
        }
    }

    /** 1.12.2 dyed black, blue, brown and white with the ink sac, lapis, cocoa beans and bone meal ({@code dye:0, 4, 3, 15}). */
    @Test
    void theOldDyesColour() {
        Object[][] dyes = {{"black_wool", 0}, {"blue_wool", 4}, {"brown_wool", 3}, {"red_wool", 1}};
        for (Object[] dye : dyes) {
            IRecipe r = RECIPES.getValue(new ResourceLocation("minecraft", (String) dye[0]));
            var grid = grid(new ItemStack(Items.DYE, 1, (Integer) dye[1]), new ItemStack(Blocks.WOOL), ItemStack.EMPTY, ItemStack.EMPTY);
            assertTrue(r.matches(grid, null), (String) dye[0]);
        }
        IRecipe gray = RECIPES.getValue(new ResourceLocation("minecraft", "gray_dye"));
        assertTrue(gray.matches(grid(new ItemStack(Items.DYE, 1, 0), new ItemStack(Items.DYE, 1, 15), ItemStack.EMPTY, ItemStack.EMPTY), null));
        assertFalse(gray.matches(grid(new ItemStack(Items.DYE, 1, 0), new ItemStack(Items.DYE, 1, 0), ItemStack.EMPTY, ItemStack.EMPTY), null));
    }
}
