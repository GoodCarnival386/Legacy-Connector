package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.Map;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.BlocksLevel;

class ItemUseTest {
    @BeforeAll
    static void boot() throws Exception {
        org.kylebeep.legacyconnector.GameForTests.living();
    }

    @Test
    void theModsLengthCounts() throws Exception {
        LivingEntity eater = EntityType.COW.create(BlocksLevel.of(Map.of()).withWorldData());
        ItemStack apple = new ItemStack(Items.APPLE);
        eater.setItemInHand(InteractionHand.MAIN_HAND, apple);
        ItemUse.start(eater, InteractionHand.MAIN_HAND, 0);
        assertFalse(eater.isUsingItem());
        ItemUse.start(eater, InteractionHand.MAIN_HAND, 500);
        assertEquals(500, eater.getUseItemRemainingTicks());
        ItemUse.start(eater, InteractionHand.MAIN_HAND, 9);
        assertEquals(500, eater.getUseItemRemainingTicks());
        ItemStack bread = new ItemStack(Items.BREAD);
        eater.setItemInHand(InteractionHand.OFF_HAND, bread);
        ItemUse.start(eater, InteractionHand.OFF_HAND, 32);
        assertSame(bread, eater.getUseItem());
        assertEquals(32, eater.getUseItemRemainingTicks());
    }
}
