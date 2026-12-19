package org.kylepitcock.legacyconnector.mixin;

import legacyconnector.v1_20_1.net.minecraftforge.network.NetworkHooks;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyRawPayload;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;

/**
 * Forge 1.20.1's {@code ServerGamePacketListenerImpl.handleCustomPayload(packet)} handed the packet to {@code NetworkHooks.onCustomPayload(packet,
 * connection)} on the game thread; 1.21.1's (NeoForge) only calls the parent, which delivers registered payloads. Mods read their own raw channels at that
 * call (a mixin) and cancel. A packet of a channel no 1.20.1 channel object owns comes back here on the game thread ({@code LegacyRawPayload.handle}) and
 * ends at the call, as it did; every other packet goes to the parent as in 1.21.1. Applied before mods' mixins.
 */
@Mixin(value = ServerGamePacketListenerImpl.class, priority = 100)
public abstract class ServerPacketListenerPayload1201Mixin extends ServerCommonPacketListenerImpl {
    protected ServerPacketListenerPayload1201Mixin(MinecraftServer server, Connection connection, CommonListenerCookie cookie) {
        super(server, connection, cookie);
    }

    /**
     * @author Legacy Connector
     * @reason NeoForge's body only calls the parent; 1.20.1 mods inject at Forge's {@code NetworkHooks.onCustomPayload} call, which this puts back for the
     * packets that reached it in Forge 1.20.1 (raw channels nobody owns)
     */
    @Overwrite
    public void handleCustomPayload(ServerboundCustomPayloadPacket packet) {
        if (LegacyRawPayload.dispatched(packet.payload())) {
            NetworkHooks.onCustomPayload(null, this.connection);
            return;
        }
        super.handleCustomPayload(packet);
    }
}
