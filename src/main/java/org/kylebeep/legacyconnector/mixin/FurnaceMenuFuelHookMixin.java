package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.inventory.AbstractFurnaceMenu;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.mixinplugin.CoremodHook;
import org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodSitesWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@link FurnaceFuelHookMixin} for the furnace's window: the fuel slot by hand and by shift-click. */
@CoremodHook
@Mixin(AbstractFurnaceMenu.class)
public abstract class FurnaceMenuFuelHookMixin {
    @Inject(method = "isFuel", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$coremodFurnaceMenuFuel(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        Boolean said = CoremodSitesWorld.furnaceFuel(stack);
        if (said != null) cir.setReturnValue(said);
    }
}
