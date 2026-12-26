package org.kylebeep.legacyconnector.v1_20_1;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_20_1.migrate.MiddleCompat;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** An empty stack stacks to 64 for a translated mod, as before item components: inventories take a slot's limit from the stack in it. */
class EmptyStackSize1201Test {

    @BeforeAll
    static void bootstrap() {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void anEmptyStackStacksToSixtyFour() {
        assertEquals(1, ItemStack.EMPTY.getMaxStackSize(), "1.21.1 itself answers 1, which is what the helpers undo");
        assertEquals(64, MiddleCompat.stackMaxStackSize(ItemStack.EMPTY));
        assertEquals(64, MiddleCompat.itemStackMaxStackSize(Items.AIR, ItemStack.EMPTY));
        assertTrue(MiddleCompat.stackStackable(ItemStack.EMPTY));
    }

    @Test
    void anotherStackKeepsItsOwnSize() {
        assertEquals(16, MiddleCompat.stackMaxStackSize(new ItemStack(Items.ENDER_PEARL)));
        assertEquals(1, MiddleCompat.stackMaxStackSize(new ItemStack(Items.IRON_SWORD)));
    }
}
