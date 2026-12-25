package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** Items without a name of their own that name each stack (RedPower's ItemParts, #310 and #312) are no technical items. */
class StackNames1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    public static class Parts extends Item {
        @Override
        public String getUnlocalizedName(ItemStack stack) {
            if (stack.getItemDamage() > 1) throw new IndexOutOfBoundsException();
            return "item.irwafer" + stack.getItemDamage();
        }
    }

    public static class Technical extends Item {}

    @Test
    void theStackNameCounts() {
        Item parts = new Parts();
        assertFalse(CreativeTabBridge.isName(parts.getUnlocalizedName()));
        assertTrue(CreativeTabBridge.namesStacks(Parts.class));
        assertTrue(CreativeTabBridge.named(new ItemStack(parts, 1, 1)));
        assertFalse(CreativeTabBridge.named(new ItemStack(parts, 1, 2)), "a kind it does not have");
    }

    @Test
    void anItemWithoutAnyNameIsTechnical() {
        assertFalse(CreativeTabBridge.namesStacks(Technical.class));
        assertFalse(CreativeTabBridge.named(new ItemStack(new Technical(), 1, 0)));
        assertFalse(CreativeTabBridge.named(null));
    }
}
