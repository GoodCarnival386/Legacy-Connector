package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.kylebeep.legacyconnector.v1_20_1.migrate.InventoryTicks1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A hosted Forge item's {@code inventoryTick} gets the slot 1.20.1 gave it: the place in the list of armour or off hand, not the one in the whole inventory
 * ({@link InventoryTicks1201#listSlot}). {@code selected} compares that slot with the held one, as Forge did. Every other item is ticked as before.
 */
@Mixin(Inventory.class)
public abstract class InventoryTickSlot1201Mixin {
    @Shadow
    public int selected;

    @WrapOperation(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;inventoryTick(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;IZ)V"), require = 0)
    private void legacyconnector$listSlot(ItemStack stack, Level level, Entity entity, int slot, boolean held, Operation<Void> original) {
        int own = InventoryTicks1201.listSlot((Inventory) (Object) this, stack, slot);
        original.call(stack, level, entity, own, own == slot ? held : own == selected);
    }
}
