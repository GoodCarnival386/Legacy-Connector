package org.kylebeep.legacyconnector.v1_13_2.migrate;

import static org.junit.jupiter.api.Assertions.*;

import java.util.List;
import java.util.Random;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.LootItemConditionalFunction;
import net.minecraft.world.level.storage.loot.functions.LootItemFunctionType;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A 1.13 loot function asked for its work and its conditions ({@link Loot1132}). */
class Loot1132Test {
    @BeforeAll
    static void game() throws Exception {
        GameForTests.boot();
    }

    private static final class Twice extends LootItemConditionalFunction {
        Twice(List<LootItemCondition> conditions) {
            super(conditions);
        }

        @Override
        protected ItemStack run(ItemStack stack, LootContext context) {
            stack.setCount(stack.getCount() * 2);
            return stack;
        }

        @Override
        public LootItemFunctionType<Twice> getType() {
            return null;
        }
    }

    @Test
    void theWorkIsDoneWithoutAskingTheConditions() {
        LootItemCondition never = LootItemRandomChanceCondition.randomChance(0).build();
        Twice twice = new Twice(List.of(never));
        assertEquals(6, Loot1132.apply(twice, new ItemStack(Items.STICK, 3), new Random(), null).getCount());
        assertArrayEquals(new LootItemCondition[] {never}, Loot1132.conditions(twice));
    }

    /** An entry is found by the name the mod gave it, else by Forge's: after the item, numbered when it comes again, "empty" for an empty one. */
    @Test
    void anEntryIsFoundByItsNameOrForges() {
        var none = new LootItemCondition[0];
        var work = new net.minecraft.world.level.storage.loot.functions.LootItemFunction[0];
        var first = LootCode1132.item(Items.STICK, 3, 0, work, none, null);
        var second = LootCode1132.item(Items.STICK, 5, 0, work, none, null);
        var named = LootCode1132.item(Items.APPLE, 7, 0, work, none, "amod:fruit");
        var empty = net.minecraft.world.level.storage.loot.entries.EmptyLootItem.emptyItem().build();
        var once = net.minecraft.world.level.storage.loot.providers.number.ConstantValue.exactly(1);
        var pool = LootCode1132.pool(new net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer[] {first, second, empty}, none, once, once, "amod:pool");
        LootCode1132.addEntry(pool, named);
        assertEquals(4, pool.entries.size());
        org.junit.jupiter.api.Assertions.assertSame(first, LootCode1132.getEntry(pool, "minecraft:stick"));
        org.junit.jupiter.api.Assertions.assertSame(second, LootCode1132.getEntry(pool, "minecraft:stick#0"));
        org.junit.jupiter.api.Assertions.assertSame(empty, LootCode1132.getEntry(pool, "empty"));
        org.junit.jupiter.api.Assertions.assertSame(named, LootCode1132.getEntry(pool, "amod:fruit"));
        org.junit.jupiter.api.Assertions.assertNull(LootCode1132.getEntry(pool, "minecraft:bone"));
        assertEquals(7, LootCode1132.weight(named));
    }
}
