package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.Test;

/** An arrow asked for its item before its own constructor set it (#659) has an empty one; only a translated mod's arrow is excused. */
class ArrowPickup1201Test {
    private final ItemStack thrown = null;

    @Test
    void anItemNotSetYetIsEmpty() {
        assertSame(ItemStack.EMPTY, ArrowPickup1201.orEmpty(() -> thrown.copy()));
        assertSame(ItemStack.EMPTY, ArrowPickup1201.orEmpty(() -> null));
    }

    @Test
    void aModernArrowFailsAsBefore() {
        assertThrows(NullPointerException.class, () -> ArrowPickup1201.early(ArrowPickup1201Test.class, () -> thrown.copy()));
    }
}
