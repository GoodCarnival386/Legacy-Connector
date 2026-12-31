package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import org.kylebeep.legacyconnector.mixinplugin.CoremodHook;
import org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodSitesWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Coremod hook site (generic, {@code CoremodSitesWorld.FURNACE_FUEL} and 1.12.2's): coremods put a hook first in {@code TileEntityFurnace.isItemFuel}, which
 * decides what hoppers and pipes may put into the fuel slot. A no-op without such a hook.
 */
@CoremodHook
@Mixin(AbstractFurnaceBlockEntity.class)
public abstract class FurnaceFuelHookMixin {
    @Inject(method = "canPlaceItem", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$coremodFurnaceFuelSlot(int slot, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (slot != 1) return;
        Boolean said = CoremodSitesWorld.furnaceFuel(stack);
        // the game takes a bucket that is no fuel too
        if (said != null && (said || !stack.is(Items.BUCKET))) cir.setReturnValue(said);
    }

    @Inject(method = "isFuel", at = @At("HEAD"), cancellable = true, require = 0)
    private static void legacyconnector$coremodFurnaceFuel(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        Boolean said = CoremodSitesWorld.furnaceFuel(stack);
        if (said != null) cir.setReturnValue(said);
    }
}
