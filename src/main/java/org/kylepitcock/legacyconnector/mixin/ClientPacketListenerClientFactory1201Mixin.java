package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundAddEntityPacket;
import org.kylepitcock.legacyconnector.v1_20_1.client.ClientSpawn1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The add packet of an entity type with a Forge custom client factory is held, on the game thread, until its extra spawn data arrives
 * ({@code ClientSpawn1201}); every other add packet is vanilla's as before.
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerClientFactory1201Mixin {
    @Inject(method = "handleAddEntity", cancellable = true, at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/util/thread/BlockableEventLoop;)V"))
    private void lc$customClientFactory(ClientboundAddEntityPacket packet, CallbackInfo ci) {
        if (ClientSpawn1201.hold(packet)) ci.cancel();
    }
}
