package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.kylepitcock.legacyconnector.v1_6_4.bridge.HandlerOverrides164;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A 1.6.4 mod's connection handler subclass that overrides a packet method gets the packet ({@link HandlerOverrides164}); the host's handling
 * runs inside the override's super call. After the activity hooks (priority), which then skip the inner pass. A no-op for every player whose
 * legacy handler overrides nothing.
 */
@Mixin(value = ServerGamePacketListenerImpl.class, priority = 1100)
public abstract class ServerGamePacketLegacyHandlerMixin {
    @Shadow
    public ServerPlayer player;

    @Inject(method = "handleMovePlayer", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$legacyFlying(ServerboundMovePlayerPacket packet, CallbackInfo ci) {
        if (HandlerOverrides164.move(player, (ServerGamePacketListenerImpl) (Object) this, packet)) ci.cancel();
    }

    @Inject(method = "handleUseItem", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$legacyUse(ServerboundUseItemPacket packet, CallbackInfo ci) {
        if (HandlerOverrides164.use(player, (ServerGamePacketListenerImpl) (Object) this, packet)) ci.cancel();
    }

    @Inject(method = "handleUseItemOn", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$legacyPlace(ServerboundUseItemOnPacket packet, CallbackInfo ci) {
        if (HandlerOverrides164.useOn(player, (ServerGamePacketListenerImpl) (Object) this, packet)) ci.cancel();
    }
}
