package org.kylepitcock.legacyconnector.core;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;

/**
 * Legacy {@code World.updateEntity} / {@code updateEntityWithOptionalForce}: one tick of the entity, now, as the legacy world ran it.
 * Mods call it to tick an entity the world does not (a preview or menu entity that was never added, an entity they hold apart) and to give
 * an entity of the world an extra tick. An entity of the level gets the level's own tick of a non-passenger (passengers tick with their
 * vehicle); one that is in no level gets the same steps directly. Only on its level's own thread: elsewhere it does nothing.
 */
public final class EntityUpdates {
    private EntityUpdates() {
    }

    /** {@code force} false: only when the entity's chunk is loaded, as the legacy world asked for the area around it. */
    public static void tick(Entity entity, boolean force) {
        if (entity == null || entity.isRemoved() || entity.isPassenger()) return;
        Level level = entity.level();
        if (level == null || !onOwnThread(level)) return;
        if (!force && !level.hasChunkAt(entity.blockPosition())) return;
        boolean inLevel = level.getEntity(entity.getId()) == entity;
        if (inLevel && level instanceof ServerLevel server) {
            server.guardEntityTick(server::tickNonPassenger, entity);
        } else if (inLevel && level.isClientSide()) {
            Client.tickInLevel(level, entity);
        } else if (!inLevel) {
            level.guardEntityTick(EntityUpdates::tickDetached, entity);
        }
    }

    /** The steps of the level's tick of a non-passenger, for an entity that no level holds. */
    private static void tickDetached(Entity entity) {
        entity.setOldPosAndRot();
        entity.tickCount++;
        entity.tick();
    }

    private static boolean onOwnThread(Level level) {
        if (level instanceof ServerLevel server) return server.getServer().isSameThread();
        return level.isClientSide() && net.neoforged.fml.loading.FMLEnvironment.dist.isClient() && Client.onRenderThread();
    }

    /** Client-only calls in their own class: a dedicated server never loads the client classes. */
    private static final class Client {
        static boolean onRenderThread() {
            return net.minecraft.client.Minecraft.getInstance().isSameThread();
        }

        static void tickInLevel(Level level, Entity entity) {
            if (level instanceof net.minecraft.client.multiplayer.ClientLevel client) client.guardEntityTick(client::tickNonPassenger, entity);
        }
    }
}
