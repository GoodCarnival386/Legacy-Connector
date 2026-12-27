package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.multiplayer.prediction.PredictiveAction;
import net.minecraft.network.protocol.Packet;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import org.kylebeep.legacyconnector.core.AfterClick;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Where a click runs and where its packet is sent ({@link AfterClick}). */
@Mixin(MultiPlayerGameMode.class)
public abstract class ClickPacketOrderMixin {
    /** Breaking and hitting a block, and an item used in the air: all of it came after the packet. */
    @WrapOperation(method = {"startDestroyBlock", "continueDestroyBlock", "useItem"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;startPrediction(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/client/multiplayer/prediction/PredictiveAction;)V"))
    private void legacyconnector$afterItsPacket(MultiPlayerGameMode mode, ClientLevel level, PredictiveAction action, Operation<Void> original) {
        AfterClick.click(true, () -> original.call(mode, level, action));
    }

    /** A click on a block: the item's first word and the block came before the packet, the item's use after it. */
    @WrapOperation(method = "useItemOn", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/MultiPlayerGameMode;startPrediction(Lnet/minecraft/client/multiplayer/ClientLevel;Lnet/minecraft/client/multiplayer/prediction/PredictiveAction;)V"))
    private void legacyconnector$aroundItsPacket(MultiPlayerGameMode mode, ClientLevel level, PredictiveAction action, Operation<Void> original) {
        AfterClick.click(false, () -> original.call(mode, level, action));
    }

    @WrapOperation(method = "performUseItemOn", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/ItemStack;useOn(Lnet/minecraft/world/item/context/UseOnContext;)Lnet/minecraft/world/InteractionResult;"))
    private InteractionResult legacyconnector$itemAfterPacket(ItemStack stack, UseOnContext context, Operation<InteractionResult> original) {
        return AfterClick.after(() -> original.call(stack, context));
    }

    @WrapOperation(method = "startPrediction", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientPacketListener;send(Lnet/minecraft/network/protocol/Packet;)V"))
    private void legacyconnector$unlessUnsent(ClientPacketListener listener, Packet<?> packet, Operation<Void> original) {
        if (AfterClick.takeUnsent()) org.kylebeep.legacyconnector.core.ClientPrediction.forgetLatest();
        else original.call(listener, packet);
    }
}
