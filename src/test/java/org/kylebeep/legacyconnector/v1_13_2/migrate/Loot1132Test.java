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
}
