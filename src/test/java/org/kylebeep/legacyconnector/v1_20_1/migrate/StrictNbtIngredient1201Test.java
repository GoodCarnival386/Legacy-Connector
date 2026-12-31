package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import java.util.stream.Stream;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Forge 1.20.1's strict NBT ingredient: the same item, the same damage and the very same tag, no more and no less; the count does not matter. */
class StrictNbtIngredient1201Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        MigrateContext.remember(HolderLookup.Provider.create(Stream.of(BuiltInRegistries.ITEM.asLookup(), BuiltInRegistries.DATA_COMPONENT_TYPE.asLookup())));
    }

    private static ItemStack stack(Item item, String nbt) throws Exception {
        ItemStack s = new ItemStack(item);
        ItemStackNbt.setTag(s, TagParser.parseTag(nbt));
        return s;
    }

    private static Ingredient json(String json) {
        return MiscCompat.legacyNbtIngredient((JsonElement) JsonParser.parseString(json));
    }

    @Test
    void onlyTheSameTagMatches() throws Exception {
        Ingredient i = json("{\"type\":\"forge:nbt\",\"item\":\"minecraft:stick\",\"nbt\":\"{a:1}\"}");
        assertTrue(i.test(stack(Items.STICK, "{a:1}")));
        assertTrue(i.test(stack(Items.STICK, "{a:1}").copyWithCount(5)));
        assertFalse(i.test(stack(Items.STICK, "{a:1,b:2}")));
        assertFalse(i.test(stack(Items.STICK, "{a:1,display:{Name:'{\"text\":\"n\"}'}}")), "a name is part of the tag");
        assertFalse(i.test(stack(Items.STICK, "{a:2}")));
        assertFalse(i.test(new ItemStack(Items.STICK)));
        assertFalse(i.test(stack(Items.DIRT, "{a:1}")));
        assertFalse(i.isSimple());
    }

    @Test
    void aNameAloneIsNotEnoughWhenThereIsMore() throws Exception {
        Ingredient i = json("{\"type\":\"forge:nbt\",\"item\":\"minecraft:stick\",\"nbt\":\"{display:{Name:'{\\\"text\\\":\\\"n\\\"}'}}\"}");
        assertTrue(i.test(stack(Items.STICK, "{display:{Name:'{\"text\":\"n\"}'}}")));
        assertFalse(i.test(stack(Items.STICK, "{display:{Name:'{\"text\":\"n\"}'},own:1}")));
        assertFalse(i.test(stack(Items.STICK, "{display:{Name:'{\"text\":\"n\"}'},RepairCost:2}")));
    }

    @Test
    void withoutATagOnlyAPlainStackMatches() throws Exception {
        Ingredient i = json("{\"type\":\"forge:nbt\",\"item\":\"minecraft:stick\"}");
        assertTrue(i.test(new ItemStack(Items.STICK)));
        assertFalse(i.test(stack(Items.STICK, "{a:1}")));
    }

    @Test
    void aToolsDamageIsPartOfIt() throws Exception {
        Ingredient fresh = json("{\"type\":\"forge:nbt\",\"item\":\"minecraft:iron_sword\",\"nbt\":{\"Damage\":0}}"), used = json("{\"type\":\"forge:nbt\",\"item\":\"minecraft:iron_sword\",\"nbt\":{\"Damage\":3}}"),
                own = json("{\"type\":\"forge:nbt\",\"item\":\"minecraft:iron_sword\",\"nbt\":{\"a\":1}}");
        ItemStack sword = new ItemStack(Items.IRON_SWORD), worn = new ItemStack(Items.IRON_SWORD);
        worn.setDamageValue(3);
        assertTrue(fresh.test(sword));
        assertFalse(fresh.test(worn));
        assertTrue(used.test(worn));
        assertFalse(used.test(sword));
        assertTrue(own.test(stack(Items.IRON_SWORD, "{a:1}")));
        assertFalse(own.test(stack(Items.IRON_SWORD, "{a:1,Damage:3}")));
    }

    @Test
    void codeThatMakesOneGetsTheSame() throws Exception {
        Ingredient i = RoundCompat.strictIngredient(stack(Items.STICK, "{a:1}"));
        assertTrue(i.test(stack(Items.STICK, "{a:1}")));
        assertFalse(i.test(stack(Items.STICK, "{a:1,b:2}")));
        assertTrue(Round6Compat.isStrictIngredient(i));
        assertFalse(Round6Compat.isPartialIngredient(i));
        assertEquals(1, ItemStackNbt.getTag(Round6Compat.strictIngredientStack(i)).getInt("a"));
        // a tag taken away leaves a removed component, which 1.20.1's tag knew nothing of
        ItemStack cleared = stack(Items.IRON_SWORD, "{Enchantments:[],display:{Name:'{\"text\":\"n\"}'}}");
        ItemStackNbt.setTag(cleared, null);
        cleared.remove(DataComponents.CUSTOM_NAME);
        assertTrue(RoundCompat.strictIngredient(new ItemStack(Items.IRON_SWORD)).test(cleared));
    }
}
