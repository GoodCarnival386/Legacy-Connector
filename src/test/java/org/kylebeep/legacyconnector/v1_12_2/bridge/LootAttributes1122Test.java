package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.world.storage.loot.LootTableManager;
import legacyconnector.v1_12_2.net.minecraft.world.storage.loot.functions.LootFunction;
import legacyconnector.v1_12_2.net.minecraft.world.storage.loot.functions.SetAttributes;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.12.2's loot function {@code set_attributes}: it was unknown, and the items came without their attributes. */
class LootAttributes1122Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static LootFunction read(String slot) {
        return LootTableManager.GSON_INSTANCE.fromJson("""
                {"function": "minecraft:set_attributes", "modifiers": [{"name": "strong", "attribute": "generic.attackDamage", "operation": "multiply_base",
                 "amount": {"min": 2, "max": 2}, "id": "11111111-2222-3333-4444-555555555555"%s}]}""".formatted(slot), LootFunction.class);
    }

    @Test
    void theStackGetsTheModifiers() {
        LootFunction function = read(", \"slot\": [\"mainhand\"]");
        assertEquals(SetAttributes.class, function.getClass());
        ItemStack stack = new ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Items.IRON_SWORD);
        var list = function.apply(stack, new Random(1), null).getTagCompound().getTagList("AttributeModifiers", 10);
        assertEquals(1, list.tagCount());
        var entry = list.getCompoundTagAt(0);
        assertEquals("generic.attackDamage", entry.getString("AttributeName"));
        assertEquals(2.0, entry.getDouble("Amount"));
        assertEquals(1, entry.getInteger("Operation"));
        assertEquals("mainhand", entry.getString("Slot"));
        assertEquals("11111111-2222-3333-4444-555555555555", entry.getUniqueId("UUID").toString());
    }

    @Test
    void aModifierWithoutASlotIsRefusedAsInItsOwnVersion() {
        assertThrows(com.google.gson.JsonParseException.class, () -> read(""));
    }
}
