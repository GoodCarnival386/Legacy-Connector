package org.kylebeep.legacyconnector.core.network;

import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Clientbound legacy messages. Mods send them from code that runs on both sides, or for a fake player; the old loaders had a server channel on a client
 * too, where it reached nobody. Today's send throws on a client that plays on another machine's server (and for a client's entity, even in single player).
 */
public final class LegacyServerSends {
    private LegacyServerSends() {}

    public static void toAll(CustomPacketPayload payload) {
        if (ServerLifecycleHooks.getCurrentServer() != null) PacketDistributor.sendToAllPlayers(payload);
    }

    public static void toPlayer(ServerPlayer player, CustomPacketPayload payload) {
        if (player != null && player.connection != null) PacketDistributor.sendToPlayer(player, payload);
    }

    /** To the players who see the entity, and with {@code self} the entity itself when it is a player. */
    public static void toTracking(Entity entity, CustomPacketPayload payload, boolean self) {
        if (entity == null || entity.level().isClientSide()) return;
        if (self) PacketDistributor.sendToPlayersTrackingEntityAndSelf(entity, payload);
        else PacketDistributor.sendToPlayersTrackingEntity(entity, payload);
    }
}
