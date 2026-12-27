package org.kylebeep.legacyconnector.v1_16_5.migrate;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

/**
 * Up to 1.16.5 {@code ServerLevel.onEntityRemoved(entity)} ended an entity's stay in the level, and {@code ServerLevel.unload(chunk)} called it for each
 * entity of the chunk: a mod hooks that call to tell an entity put to sleep with its chunk from one that is gone (and keeps what belongs to the first).
 * Since 1.17 the entity section manager tells {@code ServerLevel$EntityCallbacks.onTrackingEnd} for both. The level has both places back
 * ({@code ServerLevelEntityRemovedLegacy1165Mixin}); they are run only when a translated mixin hooks one.
 */
public final class EntityRemoved1165 {
    private EntityRemoved1165() {}

    /** A level with the two places put back. */
    public interface Level {
        /** {@code rest} is what 1.21.1 does for an entity that leaves the level. */
        void legacyconnector$leaves(Entity entity, Runnable rest);
    }

    /** Whether the entity goes with its chunk (it is hidden first and removed for that reason later); players never did. */
    public static boolean withItsChunk(Entity entity) {
        return !(entity instanceof ServerPlayer) && withItsChunk(entity.getRemovalReason());
    }

    static boolean withItsChunk(Entity.RemovalReason reason) {
        return reason == null || reason == Entity.RemovalReason.UNLOADED_TO_CHUNK;
    }
}
