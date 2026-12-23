package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import legacyconnector.v1_20_1.net.minecraftforge.common.util.ITeleporter;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.portal.DimensionTransition;

/**
 * Forge's {@code entity.changeDimension(level, teleporter)} (1.14.4 to 1.20.1) on 1.21.1's {@code changeDimension(DimensionTransition)}.
 *
 * <p>Forge asked {@code teleporter.placeEntity(entity, from, to, yaw, reposition)} in the middle of the move: the respawn packet was sent and the player had
 * left the old level before the call, the old entity was removed after it. A teleporter that calls {@code reposition} gets the whole 1.21.1 move there. One
 * that does not (the usual shape of generated mods) places the traveller itself: {@code player.setLevel(to)}, {@code to.addDuringPortalTeleport(player)}. The
 * client was then never told of the new level and the player stayed in both. For such a player the add ({@link #addDuringTeleport}) makes the 1.21.1 move to
 * where the teleporter has put the player; for another entity the original is removed once its copy stands in the new level. The decisions are in
 * {@link TeleporterTravel1201}.</p>
 */
public final class DimensionTravel1201 {
    private DimensionTravel1201() {}

    private static final TeleporterTravel1201<Entity, ServerLevel> TRAVEL = new TeleporterTravel1201<>(new Server());
    private static final TravelEvents1201 EVENTS = new TravelEvents1201();

    public static Entity changeDimension(Entity entity, ServerLevel level, ITeleporter teleporter) {
        LegacyPortalInfo same = here(entity);
        // the game's own PortalForcer, an ITeleporter to Forge and none here (a mod's subclass is one, ForcerTeleporter1201Pass): the vanilla move
        if (!((Object) teleporter instanceof ITeleporter) || !(entity.level() instanceof ServerLevel from)) return entity.changeDimension(transition(level, same));
        LegacyPortalInfo asked = teleporter.getPortalInfo(entity, level, destination -> same);
        DimensionTransition transition = transition(level, asked == null ? same : asked);
        java.util.List<Runnable> events;
        Entity placed;
        EVENTS.begin(entity);
        try {
            placed = TRAVEL.travel(entity, level, () -> entity.changeDimension(transition),
                    reposition -> teleporter.placeEntity(entity, from, level, entity.getYRot(), spawnPortal -> reposition.get()));
        } finally {
            events = EVENTS.end();
        }
        events.forEach(Runnable::run);
        return placed;
    }

    /** Whether the "player changed dimension" event waits for the teleporter that is placing this player ({@link TravelEvents1201}). */
    public static boolean holdChangedEvent(Entity player, Runnable event) {
        return EVENTS.hold(player, event);
    }

    /** {@code level.addDuringPortalTeleport(player)} and {@code addDuringCommandTeleport(player)}. */
    public static void addDuringTeleport(ServerLevel level, ServerPlayer player) {
        TRAVEL.add(level, player);
    }

    private static LegacyPortalInfo here(Entity entity) {
        return new LegacyPortalInfo(entity.position(), entity.getDeltaMovement(), entity.getYRot(), entity.getXRot());
    }

    private static DimensionTransition transition(ServerLevel level, LegacyPortalInfo info) {
        return new DimensionTransition(level, info.pos, info.speed, info.yRot, info.xRot, DimensionTransition.DO_NOTHING);
    }

    private static final class Server implements TeleporterTravel1201.Game<Entity, ServerLevel> {
        @Override
        public boolean isPlayer(Entity entity) {
            return entity instanceof ServerPlayer;
        }

        @Override
        public ServerLevel level(Entity entity) {
            return entity.level() instanceof ServerLevel level ? level : null;
        }

        @Override
        public void setLevel(Entity entity, ServerLevel level) {
            ((ServerPlayer) entity).setServerLevel(level);
        }

        @Override
        public boolean holds(ServerLevel level, Entity entity) {
            return entity instanceof ServerPlayer player ? level.players().contains(player) : level.getEntity(entity.getId()) == entity;
        }

        @Override
        public Entity move(Entity player, ServerLevel to) {
            return player.changeDimension(transition(to, here(player)));
        }

        @Override
        public Runnable putBack(Entity entity) {
            if (!(entity instanceof ServerPlayer player)) return () -> {};
            net.minecraft.world.phys.Vec3 at = player.position();
            float yRot = player.getYRot(), xRot = player.getXRot();
            return () -> {
                if (!at.equals(player.position())) player.connection.teleport(at.x, at.y, at.z, yRot, xRot);
            };
        }

        @Override
        public void add(ServerLevel level, Entity player) {
            level.addDuringTeleport(player);
        }

        @Override
        public boolean allowed(Entity entity, ServerLevel to) {
            return net.neoforged.neoforge.common.CommonHooks.onTravelToDimension(entity, to.dimension());
        }

        @Override
        public void leave(Entity original) {
            original.setRemoved(Entity.RemovalReason.CHANGED_DIMENSION);
        }

        @Override
        public void discard(Entity copy) {
            copy.discard();
        }

        @Override
        public boolean isRemoved(Entity entity) {
            return entity.isRemoved();
        }
    }
}
