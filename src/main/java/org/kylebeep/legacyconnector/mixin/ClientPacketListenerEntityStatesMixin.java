package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundEntityEventPacket;
import org.kylebeep.legacyconnector.core.client.EntityStates;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A mod's entity hears its own state numbers where the game has since given them a meaning, see {@link EntityStates}. */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerEntityStatesMixin {
    @Shadow
    private ClientLevel level;

    /** Asked before the game's own switch over the number, when the entity is known to be there. */
    @Inject(method = "handleEntityEvent", at = @At(value = "INVOKE", ordinal = 0,
            target = "Lnet/minecraft/network/protocol/game/ClientboundEntityEventPacket;getEventId()B"), cancellable = true)
    private void legacyconnector$ownStates(ClientboundEntityEventPacket packet, CallbackInfo ci) {
        var entity = packet.getEntity(level);
        if (entity != null && EntityStates.told(entity, packet.getEventId())) ci.cancel();
    }
}
