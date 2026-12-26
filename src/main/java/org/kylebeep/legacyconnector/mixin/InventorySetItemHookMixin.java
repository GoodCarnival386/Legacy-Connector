package org.kylebeep.legacyconnector.mixin;

import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.mixinplugin.CoremodHook;
import org.kylebeep.legacyconnector.v1_12_2.bridge.CoremodSitesGame1122b;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Coremod hook site (generic, {@code CoremodSitesGame1122b.PLAYER_SLOT_SET}): 1.12.2 coremods put a hook first thing into
 * {@code InventoryPlayer.setInventorySlotContents}, which a client's slot packets go through. A no-op without such a hook.
 */
@CoremodHook
@Mixin(Inventory.class)
public abstract class InventorySetItemHookMixin {
    @Shadow
    @Final
    public Player player;

    @Inject(method = "setItem", at = @At("HEAD"), require = 0)
    private void legacyconnector$coremodSlotSet(int index, ItemStack stack, CallbackInfo ci) {
        if (CoremodSitesGame1122b.PLAYER_SLOT_SET.listed()) CoremodSitesGame1122b.playerSlotSet(player, index, stack);
    }
}
