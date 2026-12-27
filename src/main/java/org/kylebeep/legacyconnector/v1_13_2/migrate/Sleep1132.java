package org.kylebeep.legacyconnector.v1_13_2.migrate;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.Player.BedSleepingProblem;

/** Sleeping in 1.13.2: {@code trySleep} answered one constant, {@code OK} among them; 1.14 answers either a problem or nothing. */
public final class Sleep1132 {
    private Sleep1132() {}

    /** {@code SleepResult.OK}, which is no problem of today's enum: null, which {@link #trySleep} answers too. */
    public static BedSleepingProblem ok() {
        return null;
    }

    /** {@code player.trySleep(pos)}. */
    public static BedSleepingProblem trySleep(Player player, BlockPos pos) {
        return player.startSleepInBed(pos).left().orElse(null);
    }

    /** {@code world.areAllPlayersAsleep()}: there is a player, and each who is not a spectator has slept long enough. */
    public static boolean allAsleep(ServerLevel level) {
        boolean any = false;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator()) continue;
            if (!player.isSleepingLongEnough()) return false;
            any = true;
        }
        return any;
    }

    /** {@code SleepingTimeCheckEvent.getSleepingLocation()}: the place itself, not an Optional. */
    public static BlockPos location(legacyconnector.v1_20_1.net.minecraftforge.event.entity.player.SleepingTimeCheckEvent event) {
        return event.getSleepingLocation().orElseGet(() -> event.getEntity().blockPosition());
    }
}
