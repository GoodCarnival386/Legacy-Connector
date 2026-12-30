package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import io.netty.buffer.Unpooled;
import net.minecraft.core.NonNullList;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * The vanilla shaped/shapeless/cooking network forms in the layout of the calling mod's version: 1.16.5-1.19.2 have no category (and shaped no
 * notification flag). A 1.19.2 mod writing its shapeless recipe by hand and delegating the read misaligned the recipe packet (pack client run 36).
 */
class VanillaWireLayoutTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static ShapelessRecipe recipe() {
        return new ShapelessRecipe("g", CraftingBookCategory.MISC, new ItemStack(Items.STONE, 2), NonNullList.of(Ingredient.EMPTY, Ingredient.of(Items.DIRT)));
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void aHandWritten1192ShapelessFormIsReadIn1192Layout() {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        buf.writeUtf("g");            // 1.19.2: group, count, ingredients, result
        buf.writeVarInt(1);
        MiscCompat.ingredientToNetwork(Ingredient.of(Items.DIRT), buf);
        MiscCompat.writeItem(buf, new ItemStack(Items.STONE, 2));
        var read = RecipeCompat.VanillaWire.read((RecipeSerializer) RecipeSerializer.SHAPELESS_RECIPE, buf, false);
        ShapelessRecipe r = assertInstanceOf(ShapelessRecipe.class, read);
        assertEquals(Items.STONE, r.getResultItem(null).getItem());
        assertEquals(2, r.getResultItem(null).getCount());
        assertFalse(buf.isReadable(), "nothing left over");
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void the1192SmithingFormHasNoTemplate() {
        var recipe = new net.minecraft.world.item.crafting.SmithingTransformRecipe(Ingredient.EMPTY, Ingredient.of(Items.DIRT),
                Ingredient.of(Items.STICK), new ItemStack(Items.STONE, 2));
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        org.junit.jupiter.api.Assertions.assertTrue(
                RecipeCompat.VanillaWire.write((RecipeSerializer) RecipeSerializer.SMITHING_TRANSFORM, buf, recipe, false), "written by the old layout");
        // what a 1.16.5 to 1.19.2 reader does: base, addition, result
        org.junit.jupiter.api.Assertions.assertTrue(MiscCompat.ingredientFromNetwork(buf).test(new ItemStack(Items.DIRT)));
        org.junit.jupiter.api.Assertions.assertTrue(MiscCompat.ingredientFromNetwork(buf).test(new ItemStack(Items.STICK)));
        assertEquals(Items.STONE, MiscCompat.readItem(buf).getItem());
        assertFalse(buf.isReadable(), "nothing left over");
    }

    /** The reader has one layout for every smithing recipe, so a recipe with a template goes out in it too. */
    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void a1192SmithingRecipeWithATemplateLeavesNothingOver() {
        var recipe = new net.minecraft.world.item.crafting.SmithingTransformRecipe(Ingredient.of(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE),
                Ingredient.of(Items.DIAMOND_SWORD), Ingredient.of(Items.NETHERITE_INGOT), new ItemStack(Items.NETHERITE_SWORD));
        var type = (RecipeSerializer) RecipeSerializer.SMITHING_TRANSFORM;
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        org.junit.jupiter.api.Assertions.assertTrue(RecipeCompat.VanillaWire.write(type, buf, recipe, false), "written by the old layout");
        var back = (net.minecraft.world.item.crafting.SmithingTransformRecipe) RecipeCompat.VanillaWire.read(type, buf, false);
        assertFalse(buf.isReadable(), "nothing left over");
        org.junit.jupiter.api.Assertions.assertTrue(back.isBaseIngredient(new ItemStack(Items.DIAMOND_SWORD)));
        org.junit.jupiter.api.Assertions.assertTrue(back.isAdditionIngredient(new ItemStack(Items.NETHERITE_INGOT)));
        assertEquals(Items.NETHERITE_SWORD, back.getResultItem(net.minecraft.core.RegistryAccess.EMPTY).getItem());
    }

    @Test
    @SuppressWarnings({"unchecked", "rawtypes"})
    void bothLayoutsRoundTrip() {
        for (boolean v1193 : new boolean[] {false, true}) {
            FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
            RecipeCompat.VanillaWire.write((RecipeSerializer) RecipeSerializer.SHAPELESS_RECIPE, buf, recipe(), v1193);
            var read = (ShapelessRecipe) RecipeCompat.VanillaWire.read((RecipeSerializer) RecipeSerializer.SHAPELESS_RECIPE, buf, v1193);
            assertEquals(1, read.getIngredients().size());
            assertEquals(2, read.getResultItem(null).getCount());
            assertFalse(buf.isReadable(), "layout " + v1193);
        }
    }
}
