package legacyconnector.v1_12_2.morph.avaritia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.morph.avaritia.block.BlockResource;
import legacyconnector.v1_12_2.morph.avaritia.recipe.AvaritiaRecipeManager;
import legacyconnector.v1_12_2.morph.avaritia.recipe.extreme.ExtremeShapedRecipe;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.inventory.Container;
import legacyconnector.v1_12_2.net.minecraft.inventory.InventoryCrafting;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.Ingredient;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.common.crafting.CraftingHelper.ShapedPrimer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The 9x9 table's recipes of 1.12.2 code, without the native mod: its items, its blocks and the craft itself need a running game. */
class ExtremeRecipesTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** A stick and, right of it, a diamond. */
    private static ExtremeShapedRecipe recipe() {
        ShapedPrimer primer = new ShapedPrimer();
        primer.width = 2;
        primer.height = 1;
        primer.input.add(Ingredient.fromItem(Items.STICK));
        primer.input.add(Ingredient.fromItem(Items.DIAMOND));
        return new ExtremeShapedRecipe(new ItemStack(Items.DIAMOND, 3), primer);
    }

    private static InventoryCrafting grid(int stick, int diamond) {
        var grid = new InventoryCrafting(new Container() {
            @Override public boolean canInteractWith(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player) { return true; }
            @Override public void onCraftMatrixChanged(legacyconnector.v1_12_2.net.minecraft.inventory.IInventory inventory) { }
        }, 9, 9);
        grid.setInventorySlotContents(stick, new ItemStack(Items.STICK));
        grid.setInventorySlotContents(diamond, new ItemStack(Items.DIAMOND));
        return grid;
    }

    @Test
    void aPatternFitsAnywhereAndMirrored() {
        ExtremeShapedRecipe recipe = recipe();
        assertTrue(recipe.matches(grid(0, 1), null));
        assertTrue(recipe.matches(grid(79, 80), null));
        assertFalse(recipe.matches(grid(8, 9), null), "not across the edge");
        assertTrue(recipe.matches(grid(41, 40), null));
        recipe.setMirrored(false);
        assertFalse(recipe.matches(grid(41, 40), null));
        assertTrue(recipe.canFit(9, 9));
        assertFalse(recipe.canFit(3, 3));
        assertEquals(3, recipe.getRecipeOutput().getCount());
    }

    @Test
    void aModCanRegisterBeforeThereIsAWorld() {
        ResourceLocation id = new ResourceLocation("extremetest", "panel");
        ExtremeShapedRecipe recipe = recipe();
        recipe.setRegistryName(id);
        assertEquals(id, recipe.getRegistryName());
        var recipes = AvaritiaRecipeManager.EXTREME_RECIPES;
        assertNull(recipes.put(id, recipe));
        assertSame(recipe, recipes.get(id));
        assertTrue(recipes.values().contains(recipe));
        assertSame(recipe, recipes.remove(id));
        assertFalse(recipes.containsKey(id));
    }

    @Test
    void theThreeStorageBlocksAreSubtypes() {
        BlockResource block = new BlockResource();
        assertEquals("avaritia:block_resource", String.valueOf(block.getRegistryName()));
        for (var type : BlockResource.Type.values()) {
            var state = block.getStateFromMeta(type.getMetadata());
            assertSame(type, state.getValue(BlockResource.VARIANT));
            assertEquals(type.getMetadata(), block.damageDropped(state));
        }
        assertSame(BlockResource.Type.NEUTRONIUM, block.getStateFromMeta(9).getValue(BlockResource.VARIANT));
    }
}
