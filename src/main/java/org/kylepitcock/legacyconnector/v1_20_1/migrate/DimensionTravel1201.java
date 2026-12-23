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
 * where the teleporter has put the player; for another entity the original is removed once its copy stands in the new level.</p>
 */
public final class DimensionTravel1201 {
    private DimensionTravel1201() {}

    /** One {@code placeEntity} call in progress. */
    private static final class Travel {
        final Entity entity;
        final ServerLevel from;
        final ServerLevel to;
        final Travel outer;
        boolean moved;

        Travel(Entity entity, ServerLevel from, ServerLevel to, Travel outer) {
            this.entity = entity;
            this.from = from;
            this.to = to;
            this.outer = outer;
        }
    }

    private static final ThreadLocal<Travel> CURRENT = new ThreadLocal<>();

    public static Entity changeDimension(Entity entity, ServerLevel level, ITeleporter teleporter) {
        LegacyPortalInfo same = here(entity);
        // PortalForcer was an ITeleporter to Forge and is none here: the vanilla move
        if (!((Object) teleporter instanceof ITeleporter) || !(entity.level() instanceof ServerLevel from)) return entity.changeDimension(transition(level, same));
        LegacyPortalInfo asked = teleporter.getPortalInfo(entity, level, destination -> same);
        DimensionTransition transition = transition(level, asked == null ? same : asked);
        Travel travel = new Travel(entity, from, level, CURRENT.get());
        CURRENT.set(travel);
        Entity placed;
        try {
            placed = teleporter.placeEntity(entity, from, level, entity.getYRot(), repositioned -> {
                travel.moved = true;
                return entity.changeDimension(transition);
            });
            if (!travel.moved && from != level) finish(travel, placed);
        } finally {
            if (travel.outer == null) CURRENT.remove();
            else CURRENT.set(travel.outer);
        }
        return placed;
    }

    /** What Forge did around a {@code placeEntity} that never asked for the vanilla move. */
    private static void finish(Travel travel, Entity placed) {
        if (travel.entity instanceof ServerPlayer player) {
            // the level was set and the player never added to it
            if (player.serverLevel() == travel.to && !travel.to.players().contains(player)) movePlayer(travel, player);
        } else if (placed != null && placed != travel.entity && placed.level() == travel.to && !travel.entity.isRemoved()) {
            travel.entity.setRemoved(Entity.RemovalReason.CHANGED_DIMENSION);
        }
    }

    /** {@code level.addDuringPortalTeleport(player)} and {@code addDuringCommandTeleport(player)}. */
    public static void addDuringTeleport(ServerLevel level, ServerPlayer player) {
        for (Travel t = CURRENT.get(); t != null; t = t.outer) {
            if (t.entity == player && !t.moved && t.to == level && t.from != level) {
                movePlayer(t, player);
                return;
            }
        }
        level.addDuringTeleport(player);
    }

    /** The 1.21.1 move of a player whose level field a teleporter has already changed: it starts from the level the player is still listed in. */
    private static void movePlayer(Travel travel, ServerPlayer player) {
        travel.moved = true;
        player.setServerLevel(travel.from);
        player.changeDimension(transition(travel.to, here(player)));
    }

    private static LegacyPortalInfo here(Entity entity) {
        return new LegacyPortalInfo(entity.position(), entity.getDeltaMovement(), entity.getYRot(), entity.getXRot());
    }

    static DimensionTransition transition(ServerLevel level, LegacyPortalInfo info) {
        return new DimensionTransition(level, info.pos, info.speed, info.yRot, info.xRot, DimensionTransition.DO_NOTHING);
    }
}
