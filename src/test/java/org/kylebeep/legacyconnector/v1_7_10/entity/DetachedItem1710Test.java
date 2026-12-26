package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;

import legacyconnector.v1_7_10.net.minecraft.entity.item.EntityItem;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** An item entity a mod makes without a world, for its renderer: another mod's hook on the modern one may not cost it its stack or stop the mod (#770). */
class DetachedItem1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static ItemStack stack(int count) {
        return ItemStack.mcc$wrap(new net.minecraft.world.item.ItemStack(Items.DIAMOND, count));
    }

    private static String shown(EntityItem entity) {
        var stack = ItemStack.mcc$toModern(entity.getEntityItem());
        return stack.getCount() + " " + stack.getItem();
    }

    @Test
    void itSurvivesAHookThatAsksForTheLevel() {
        var before = EntityItem.mcc$levelless;
        try {
            EntityItem.mcc$levelless = () -> { throw new NullPointerException("the entity's level"); };
            EntityItem entity = new EntityItem(null, 0, 0, 0, stack(3));
            assertEquals("3 minecraft:diamond", shown(entity));
            entity.setEntityItemStack(stack(2));
            assertEquals("2 minecraft:diamond", shown(entity));
        } finally {
            EntityItem.mcc$levelless = before;
        }
        assertEquals("4 minecraft:diamond", shown(new EntityItem(null, 0, 0, 0, stack(4))));
    }
}
