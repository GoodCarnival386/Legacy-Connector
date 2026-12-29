package org.kylebeep.legacyconnector.v1_13_2.migrate;

import net.minecraft.world.Container;
import net.minecraft.world.inventory.FurnaceFuelSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;

/** 1.13's {@code SlotFurnaceFuel}, made without a menu: it takes what burns, and buckets. Since 1.14 the slot asks the furnace's own menu, which a mod's window has not. */
public class FuelSlot1132 extends FurnaceFuelSlot {
    public FuelSlot1132(Container inventory, int slot, int x, int y) {
        super(null, inventory, slot, x, y);
    }

    @Override
    public boolean mayPlace(ItemStack stack) {
        return AbstractFurnaceBlockEntity.isFuel(stack) || isBucket(stack);
    }
}
