package org.kylebeep.legacyconnector.core.pack;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentPredicate;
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

    /** NeoForge's ingredient types are not registered in a unit test, so its components are written here as that ingredient writes them. */
    @Test
    void enchantedIngredientsAreWrittenByName() {
        HolderLookup.Provider world = VanillaRegistries.createLookup();
        var enchantments = world.lookupOrThrow(Registries.ENCHANTMENT);
        ItemStack book = net.minecraft.world.item.EnchantedBookItem.createForEnchantment(
                new net.minecraft.world.item.enchantment.EnchantmentInstance(enchantments.getOrThrow(Enchantments.MENDING), 1));
        ItemStack other = net.minecraft.world.item.EnchantedBookItem.createForEnchantment(
                new net.minecraft.world.item.enchantment.EnchantmentInstance(enchantments.getOrThrow(Enchantments.LOOTING), 2));
        JsonObject json = RecipeStacks.named(book, plain -> {
            JsonObject o = new JsonObject();
            o.add("components", DataComponentPredicate.CODEC.encodeStart(RecipeStacks.ops(), DataComponentPredicate.allOf(plain.getComponents())).getOrThrow());
            return o;
        }).getAsJsonObject();
        var wanted = DataComponentPredicate.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, world), json.get("components")).getOrThrow();
        assertTrue(wanted.test(book));
        assertFalse(wanted.test(other), "a book with another enchantment is another ingredient");
        assertFalse(wanted.test(new ItemStack(Items.ENCHANTED_BOOK)));
    }

    /** A book a mod's recipe asks for, as the bridge has it while the mods load: the old version's list, which no registry could turn into a component yet. */
    @Test
    void aListWaitingForAWorldIsAskedForByName() {
        var names = new org.kylebeep.legacyconnector.core.EnchantmentLists.Names() {
            @Override
            public net.minecraft.resources.ResourceLocation modern(int id) {
                return id == 32 ? Enchantments.EFFICIENCY.location() : null;
            }

            @Override
            public int legacy(net.minecraft.resources.ResourceLocation id) {
                return id.equals(Enchantments.EFFICIENCY.location()) ? 32 : -1;
            }
        };
        var entry = new net.minecraft.nbt.CompoundTag();
        entry.putShort("id", (short) 32);
        entry.putShort("lvl", (short) 2);
        var list = new net.minecraft.nbt.ListTag();
        list.add(entry);
        var tag = new net.minecraft.nbt.CompoundTag();
        tag.put("StoredEnchantments", list);
        ItemStack legacy = new ItemStack(Items.ENCHANTED_BOOK);
        legacy.set(net.minecraft.core.component.DataComponents.CUSTOM_DATA, net.minecraft.world.item.component.CustomData.of(tag));
        JsonObject json = RecipeStacks.named(legacy, names, plain -> {
            JsonObject o = new JsonObject();
            o.add("components", DataComponentPredicate.CODEC.encodeStart(RecipeStacks.ops(), DataComponentPredicate.allOf(plain.getComponents())).getOrThrow());
            return o;
        }).getAsJsonObject();
        HolderLookup.Provider world = VanillaRegistries.createLookup();
        var efficiency = world.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.EFFICIENCY);
        var wanted = DataComponentPredicate.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, world), json.get("components")).getOrThrow();
        assertTrue(wanted.test(net.minecraft.world.item.EnchantedBookItem.createForEnchantment(new net.minecraft.world.item.enchantment.EnchantmentInstance(efficiency, 2))));
        assertFalse(wanted.test(net.minecraft.world.item.EnchantedBookItem.createForEnchantment(new net.minecraft.world.item.enchantment.EnchantmentInstance(efficiency, 1))));
        assertTrue(legacy.has(net.minecraft.core.component.DataComponents.CUSTOM_DATA), "the given stack keeps its list");
    }

    @Test
    void eachListedStackKeepsItsOwnEnchantments() {
        HolderLookup.Provider world = VanillaRegistries.createLookup();
        ItemStack sword = new ItemStack(Items.IRON_SWORD);
        sword.enchant(world.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.LOOTING), 3);
        JsonObject json = RecipeStacks.named(java.util.List.of(new ItemStack(Items.STICK), sword), "stacks", plain -> {
            JsonObject o = new JsonObject();
            var all = new com.google.gson.JsonArray();
            for (ItemStack s : plain) all.add(ItemStack.CODEC.encodeStart(RecipeStacks.ops(), s).getOrThrow());
            o.add("stacks", all);
            return o;
        }).getAsJsonObject();
        var stacks = json.getAsJsonArray("stacks");
        assertFalse(stacks.get(0).getAsJsonObject().has("components"));
        ItemStack read = ItemStack.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, world), stacks.get(1)).getOrThrow();
        assertEquals(sword.getEnchantments(), read.getEnchantments());
    }

    @Test
    void plainResultsStayAsTheyWere() {
        JsonObject json = RecipeStacks.encode(new ItemStack(Items.STICK, 4)).getAsJsonObject();
        assertEquals("minecraft:stick", json.get("id").getAsString());
        assertEquals(4, json.get("count").getAsInt());
        assertFalse(json.has("components"));
    }
}
