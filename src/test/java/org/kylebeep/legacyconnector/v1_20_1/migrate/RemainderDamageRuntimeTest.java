package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class RemainderDamageRuntimeTest {
    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.boot();
    }

    @Test
    void damageStaysAsSet() {
        ItemStack stack = new ItemStack(Items.IRON_PICKAXE);
        int max = stack.getMaxDamage();
        RemainderDamage1201.set(stack, max + 1);
        assertEquals(max + 1, RemainderDamage1201.get(stack));
        assertEquals(max, stack.getDamageValue()); // the game's own reading stays clamped
    }
}
