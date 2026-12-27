package org.kylebeep.legacyconnector.mixin;

import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityBoat;
import net.minecraft.network.protocol.game.ServerboundPaddleBoatPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.kylebeep.legacyconnector.v1_12_2.entity.Host1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The paddles of a 1.12.2 mod's boat, which is no {@code Boat} of the game: the server hears of them from its rider, as {@code NetHandlerPlayServer.processSteerBoat} did. */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class OwnBoat1122Mixin {
    @Shadow public ServerPlayer player;

    @Inject(method = "handlePaddleBoat", at = @At("TAIL"), require = 0)
    private void legacyconnector$ownBoat(ServerboundPaddleBoatPacket packet, CallbackInfo ci) {
        if (player.getControlledVehicle() instanceof Host1122 host && host.mcc$legacy() instanceof EntityBoat boat) boat.setPaddleState(packet.getLeft(), packet.getRight());
    }
}
