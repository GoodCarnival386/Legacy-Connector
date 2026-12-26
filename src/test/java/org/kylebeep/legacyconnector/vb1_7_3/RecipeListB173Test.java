package org.kylebeep.legacyconnector.vb1_7_3;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import legacyconnector.vb1_7_3.net.minecraft.block.Block;
import legacyconnector.vb1_7_3.net.minecraft.inventory.CraftingInventory;
import legacyconnector.vb1_7_3.net.minecraft.item.Item;
import legacyconnector.vb1_7_3.net.minecraft.item.ItemStack;
import legacyconnector.vb1_7_3.net.minecraft.recipe.*;
import legacyconnector.vb1_7_3.net.minecraft.src.ModLoader;
import org.junit.jupiter.api.*;

/** {@code CraftingManager.getRecipeList()} and the furnace map of a Beta mod: the game's recipes are in them, and what a mod does to them reaches the pack. */
class RecipeListB173Test {
    @BeforeAll static void start() throws ReflectiveOperationException {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        VanillaB173.init();
    }

    private List<Object> crafting;
    private Map<Object, Object> smelting;
    private List<Object> craftingBefore;
    private Map<Object, Object> smeltingBefore;

    @SuppressWarnings("unchecked")
    @BeforeEach void remember() {
        crafting = CraftingRecipeManager.getInstance().getRecipes();
        smelting = SmeltingRecipeManager.getInstance().getRecipes();
        craftingBefore = new ArrayList<>(crafting);
        smeltingBefore = new LinkedHashMap<>(smelting);
    }

    @AfterEach void restore() {
        crafting.clear();
        crafting.addAll(craftingBefore);
        smelting.clear();
        smelting.putAll(smeltingBefore);
    }

    private static List<String> pack() {
        Map<String, Supplier<byte[]>> out = new LinkedHashMap<>();
        RecipesB173.generate(out);
        return out.entrySet().stream().map(e -> e.getKey() + " " + new String(e.getValue().get(), StandardCharsets.UTF_8)).toList();
    }

    private int find(int output) {
        for (int i = 0; i < crafting.size(); i++) if (((CraftingRecipe) crafting.get(i)).getOutput().itemId == output) return i;
        return -1;
    }

    @Test void theGamesRecipesAreListedInBetasOrder() {
        System.out.println("listed: " + crafting.size() + " crafting, " + smelting.size() + " smelting");
        assertTrue(crafting.size() > 120, "Beta had 151, chain armour from fire among them: " + crafting.size());
        for (int i = 1; i < crafting.size(); i++) assertTrue(RecipesB173.ORDER.compare((CraftingRecipe) crafting.get(i - 1), (CraftingRecipe) crafting.get(i)) <= 0);
        var chest = (ShapedRecipe) crafting.get(find(54));
        assertEquals(9, chest.getSize());
        assertNull(chest.input[4]);
        assertEquals(5, chest.input[0].itemId);
        assertEquals(-1, chest.input[0].getDamage());
        assertTrue(find(76) >= 0, "the redstone torch one holds, not the unlit block");
        assertEquals(-1, find(75));
        assertSame(crafting, ModLoaderReads.crafting());
    }

    private static final class ModLoaderReads {
        static Object crafting() {
            return ModLoader.getPrivateValue(CraftingRecipeManager.class, CraftingRecipeManager.getInstance(), 1);
        }
    }

    @Test void aModsRecipesFollowAndCanBeTakenOutOrReplaced() {
        int at = crafting.size();
        ModLoader.AddRecipe(new ItemStack(1, 2, 0), "XY", 'X', Block.BLOCKS[4], 'Y', new ItemStack(280, 1, 0));
        ModLoader.AddShapelessRecipe(new ItemStack(3, 1, 0), Item.ITEMS[265], Block.BLOCKS[12]);
        assertEquals(at + 2, crafting.size());
        var first = (ShapedRecipe) crafting.get(at);
        assertEquals(2, first.getOutput().count);
        assertEquals(-1, first.input[0].getDamage());
        assertEquals(0, ((ItemStack) ((ShapelessRecipe) crafting.get(at + 1)).input.get(1)).getDamage());
        assertEquals(1, pack().stream().filter(s -> s.contains("minecraft_stone.json")).count());

        var other = new ShapelessRecipe(new ItemStack(45, 1, 0), new ArrayList<>(List.of(new ItemStack(265, 1, 0))));
        crafting.set(at, other);
        assertSame(other, crafting.get(at));
        assertEquals(3, ((CraftingRecipe) crafting.get(at + 1)).getOutput().itemId);
        var files = pack();
        assertTrue(files.stream().noneMatch(s -> s.contains("minecraft_stone.json")), files.toString());
        assertTrue(files.stream().anyMatch(s -> s.contains("minecraft_bricks.json") && s.contains("iron_ingot")), files.toString());
        assertFalse(RecipesB173.changedSinceGenerate());
        crafting.remove(other);
        assertTrue(RecipesB173.changedSinceGenerate());
        assertTrue(RecipesB173.removedCrafting().isEmpty());
    }

    /** Better Coal writes every order of four plants. */
    @Test void aShapelessRecipeInEveryOrderIsOneRecipe() {
        int[] plants = {6, 31, 37, 38, 39, 40, 81, 86, 260, 295, 296, 338};
        long start = System.nanoTime();
        for (int a : plants) for (int b : plants) for (int c : plants) for (int d : plants) {
            ModLoader.AddShapelessRecipe(new ItemStack(263, 2, 1), new ItemStack(a, 1, 0), new ItemStack(b, 1, 0), new ItemStack(c, 1, 0), new ItemStack(d, 1, 0));
        }
        long files = pack().stream().filter(s -> s.contains("charcoal")).count();
        long made = System.nanoTime();
        assertFalse(RecipesB173.changedSinceGenerate());
        System.out.println("20736 recipes: " + files + " files, " + (made - start) / 1000000 + " ms, asked for a change in " + (System.nanoTime() - made) / 1000 + " us");
        assertEquals(1365, files); // 12 kinds, 4 of them, in no order
    }

    @Test void oneOfTheGamesRecipesTakenOutLeavesTheGame() {
        crafting.remove(find(54));
        assertEquals("[minecraft:chest]", RecipesB173.removedCrafting().toString());
        Map<String, Supplier<byte[]>> out = new LinkedHashMap<>();
        RecipesB173.generateRemovals(out);
        assertEquals(java.util.Set.of("data/minecraft/recipe/chest.json"), out.keySet());
    }

    private static final class Own implements CraftingRecipe {
        @Override public boolean matches(CraftingInventory grid) {
            return grid.getStack(1, 0) != null && grid.getStack(1, 0).itemId == 265 && grid.getStack(0, 0).itemId == 4;
        }

        @Override public ItemStack craft(CraftingInventory grid) {
            return new ItemStack(264, grid.getStack(1, 0).count, 0);
        }

        @Override public int getSize() {
            return 2;
        }

        @Override public ItemStack getOutput() {
            return null;
        }
    }

    @Test void aModsOwnRecipeClassDecidesItself() {
        var own = new Own();
        crafting.add(own);
        assertTrue(pack().stream().anyMatch(s -> s.contains("\"type\":\"legacyconnector:beta_recipe\"")));
        var recipe = new CustomRecipeB173(CustomRecipeB173.indexOf(own));
        var cobble = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.COBBLESTONE);
        var iron = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.IRON_INGOT, 3);
        var right = net.minecraft.world.item.crafting.CraftingInput.of(2, 1, List.of(cobble, iron));
        assertTrue(recipe.matches(right, null));
        assertEquals("3 minecraft:diamond", recipe.assemble(right, null).toString());
        assertFalse(recipe.matches(net.minecraft.world.item.crafting.CraftingInput.of(2, 1, List.of(iron, cobble)), null));
    }

    @Test void theFurnaceMapHoldsTheGamesRecipesAndTakesChanges() {
        assertEquals(265, ((ItemStack) smelting.get(15)).itemId);
        assertEquals(1, ((ItemStack) smelting.get(4)).itemId);
        assertEquals(1, ((ItemStack) smelting.get(17)).getDamage(), "charcoal");
        assertEquals(265, SmeltingRecipeManager.getInstance().craft(15).itemId);
        assertTrue(RecipesB173.removedSmelting().isEmpty());
        assertTrue(pack().stream().noneMatch(s -> s.contains("b173_smelting")));

        smelting.remove(15);
        smelting.put(4, new ItemStack(264, 1, 0));
        SmeltingRecipeManager.getInstance().addRecipe(3, new ItemStack(45, 1, 0));
        SmeltingRecipeManager.getInstance().addRecipe(3, new ItemStack(47, 1, 0));
        assertTrue(RecipesB173.removedSmelting().containsAll(List.of("minecraft:iron_ore", "minecraft:cobblestone")));
        assertFalse(RecipesB173.removedSmelting().contains("minecraft:gold_ore"));
        var files = pack().stream().filter(s -> s.contains("b173_smelting")).toList();
        assertEquals(2, files.size(), files.toString());
        assertTrue(files.stream().anyMatch(s -> s.contains("bookshelf")) && files.stream().anyMatch(s -> s.contains("cobblestone") && s.contains("diamond")), files.toString());
        assertEquals(264, SmeltingRecipeManager.getInstance().craft(4).itemId);
    }

    /** One list object, as in Beta: a kept one shows what ModLoader registers later and takes additions after it. */
    @Test void aKeptListIsLive() {
        assertSame(crafting, CraftingRecipeManager.getInstance().getRecipes());
        int at = crafting.size();
        ModLoader.AddRecipe(new ItemStack(1, 1, 0), "X", 'X', Block.BLOCKS[4]);
        assertEquals(at + 1, crafting.size());
        var own = new Own();
        crafting.add(own);
        assertSame(own, crafting.get(at + 1));
        ModLoader.AddShapelessRecipe(new ItemStack(3, 1, 0), Block.BLOCKS[12]);
        assertEquals(3, ((CraftingRecipe) crafting.get(crafting.size() - 1)).getOutput().itemId);
        assertSame(smelting, SmeltingRecipeManager.getInstance().getRecipes());
        ModLoader.AddSmelting(3, new ItemStack(45, 1, 0));
        assertEquals(45, ((ItemStack) smelting.get(3)).itemId);
    }
}
