package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientCommonPacketListenerImpl;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.multiplayer.CommonListenerCookie;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyRawPayload;
import org.spongepowered.asm.mixin.Mixin;

/**
 * 1.20.1's {@code ClientPacketListener.handleCustomPayload(ClientboundCustomPayloadPacket)}, put back so that 1.20.1 mods' injections into it still have a
 * target ({@code E} row of {@code forward/1.20.1/mixin-targets.tsv}). 1.21.1 handles the packet in the parent class only; 1.20.1 mods that read their own
 * raw channels at the head of this method (packet id and bytes, translated by {@code FacadeCompat}) and cancel it saw every custom payload there. The method
 * hands the packet on to the parent as before. A packet of a channel no 1.20.1 channel object owns comes back here once more on the game thread
 * ({@code LegacyRawPayload.handle}, as Forge's {@code ensureRunningOnSameThread} re-entered the method) and ends where Forge 1.20.1 ended it, at the
 * "Unknown custom packet identifier" warning, a call mods inject at to read their raw channels. Applied before mods' mixins.
 */
@Mixin(value = ClientPacketListener.class, priority = 100)
public abstract class ClientPacketListenerPayload1201Mixin extends ClientCommonPacketListenerImpl {
    protected ClientPacketListenerPayload1201Mixin(Minecraft minecraft, Connection connection, CommonListenerCookie cookie) {
        super(minecraft, connection, cookie);
    }

    @Override
    public void handleCustomPayload(ClientboundCustomPayloadPacket packet) {
        if (LegacyRawPayload.dispatched(packet.payload())) {
            LegacyRawPayload.unknownChannelLogger(packet.payload()).warn("Unknown custom packet identifier: {}", LegacyRawPayload.idOf(packet.payload()));
            return;
        }
        super.handleCustomPayload(packet);
    }
}
