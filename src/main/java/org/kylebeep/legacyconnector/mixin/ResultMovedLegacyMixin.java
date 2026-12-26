package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.core.CraftedItems;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A shift-click on the result of the player's own 2x2 grid. The crafting table tells the item before the stack moves, this menu only the emptied stack
 * afterwards, which is no item any more: a hosted item that writes its data when it is crafted came out blank.
 */
@Mixin(InventoryMenu.class)
public abstract class ResultMovedLegacyMixin {
    @WrapOperation(method = "quickMoveStack", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/InventoryMenu;moveItemStackTo(Lnet/minecraft/world/item/ItemStack;IIZ)Z", ordinal = 0), require = 0)
    private boolean legacyconnector$tellCrafted(InventoryMenu menu, ItemStack stack, int from, int to, boolean backwards, Operation<Boolean> original, Player player, int index) {
        if (index == InventoryMenu.RESULT_SLOT) CraftedItems.beforeMove(stack, player);
        return original.call(menu, stack, from, to, backwards);
    }
}
