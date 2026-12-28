package org.kylebeep.legacyconnector.v1_13_2.migrate;

import java.util.Collections;
import java.util.Set;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import org.kylebeep.legacyconnector.v1_16_5.migrate.TrackedPlayers1165;

/** 1.13.2's {@code EntityTracker} of a level ({@code worldServer.getEntityTracker()}): who sees an entity, and packets to them. The chunk map does it since 1.14. */
public class Tracker1132 {
    private final ServerLevel level;

    public Tracker1132(ServerLevel level) {
        this.level = level;
    }

    /** Forge's {@code getTrackingPlayers(entity)}: read only, empty for an entity nobody tracks. */
    public Set<ServerPlayer> getTrackingPlayers(Entity entity) {
        ChunkMap.TrackedEntity tracked = level.getChunkSource().chunkMap.entityMap.get(entity.getId());
        return tracked == null ? Collections.emptySet() : Collections.unmodifiableSet(TrackedPlayers1165.seenBy(tracked));
    }

    /** {@code sendToTracking(entity, packet)}. */
    public void func_151247_a(Entity entity, Packet<?> packet) {
        level.getChunkSource().broadcast(entity, packet);
    }

    /** {@code sendToTrackingAndSelf(entity, packet)}. */
    public void func_151248_b(Entity entity, Packet<?> packet) {
        level.getChunkSource().broadcastAndSend(entity, packet);
    }
}
