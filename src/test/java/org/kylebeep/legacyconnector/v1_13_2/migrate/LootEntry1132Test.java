package org.kylebeep.legacyconnector.v1_13_2.migrate;

import static org.junit.jupiter.api.Assertions.*;

import com.google.gson.JsonObject;
import com.google.gson.JsonSerializationContext;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Random;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntry;
import net.minecraft.world.level.storage.loot.entries.LootPoolEntryContainer;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A loot entry class of a 1.13.2 mod takes its place in a pool of today. */
class LootEntry1132Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    private static final class Two extends LootEntry1132 {
        Two(int weight, int quality, LootItemCondition... conditions) {
            super(weight, quality, conditions, "amod:two");
        }

        @Override
        public void func_186363_a(Collection<ItemStack> stacks, Random random, LootContext context) {
            stacks.add(new ItemStack(Items.STICK, random.nextInt(1) + 1));
            stacks.add(new ItemStack(Items.APPLE));
        }

        @Override
        protected void func_186362_a(JsonObject json, JsonSerializationContext context) {}
    }

    private static LootContext context() throws ReflectiveOperationException {
        var context = org.kylebeep.legacyconnector.Allocated.of(LootContext.class);
        org.kylebeep.legacyconnector.Allocated.set(context, LootContext.class, "random", net.minecraft.util.RandomSource.create(1));
        return context;
    }

    @Test
    void whatItGivesAndItsWeight() throws ReflectiveOperationException {
        List<LootPoolEntry> entries = new ArrayList<>();
        LootContext context = context();
        assertTrue(new Two(10, 3).expand(context, entries::add));
        assertEquals(1, entries.size());
        assertEquals(10, entries.getFirst().getWeight(0));
        assertEquals(16, entries.getFirst().getWeight(2));
        assertEquals(0, entries.getFirst().getWeight(-9));
        List<ItemStack> given = new ArrayList<>();
        entries.getFirst().createItemStack(given::add, context);
        assertEquals(List.of(Items.STICK, Items.APPLE), given.stream().map(ItemStack::getItem).toList());
    }

    @Test
    void aConditionKeepsItOut() throws ReflectiveOperationException {
        LootItemCondition never = net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition.randomChance(0).build();
        assertFalse(new Two(1, 0, never).expand(context(), e -> fail("not this one")));
    }

    @Test
    void itIsFoundByItsName() {
        var entry = new Two(1, 0);
        var once = ConstantValue.exactly(1);
        var pool = LootCode1132.pool(new LootPoolEntryContainer[] {entry}, new LootItemCondition[0], once, once, "amod:pool");
        assertSame(entry, LootCode1132.getEntry(pool, "amod:two"));
        assertEquals("amod:two", entry.getEntryName());
    }
}
