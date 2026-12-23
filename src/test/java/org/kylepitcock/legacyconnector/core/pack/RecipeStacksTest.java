package org.kylepitcock.legacyconnector.core.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A recipe result with enchantments is written when the registries at hand know no enchantment (or those of another world). */
class RecipeStacksTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void enchantedResultsAreWrittenByName() {
        HolderLookup.Provider world = VanillaRegistries.createLookup();
        var enchantments = world.lookupOrThrow(Registries.ENCHANTMENT);
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.enchant(enchantments.getOrThrow(Enchantments.FIRE_ASPECT), 2);
        sword.enchant(enchantments.getOrThrow(Enchantments.LOOTING), 1);
        JsonObject json = RecipeStacks.encode(sword).getAsJsonObject();
        ItemStack read = ItemStack.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, world), json).getOrThrow();
        assertEquals(sword.getEnchantments(), read.getEnchantments());
        assertEquals(2, sword.getEnchantments().size(), "the given stack keeps its enchantments");
    }

    @Test
    void plainResultsStayAsTheyWere() {
        JsonObject json = RecipeStacks.encode(new ItemStack(Items.STICK, 4)).getAsJsonObject();
        assertEquals("minecraft:stick", json.get("id").getAsString());
        assertEquals(4, json.get("count").getAsInt());
        assertFalse(json.has("components"));
    }
}
