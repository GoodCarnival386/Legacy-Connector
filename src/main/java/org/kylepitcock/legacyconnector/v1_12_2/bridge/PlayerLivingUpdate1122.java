package org.kylepitcock.legacyconnector.v1_12_2.bridge;

import java.util.function.Predicate;
import net.minecraft.world.entity.player.Player;

/**
 * Where a player's 1.12.2 {@code LivingUpdateEvent} is posted: at {@code Player.tick}'s {@code super.tick()} call, as 1.12.2 posted it
 * first in {@code EntityLivingBase.onUpdate}, after {@code EntityPlayer.onUpdate} had reset noClip to {@code isSpectator()}. Without
 * that order a handler's noClip (Speedster Heroes' phasing) was undone before the move. Holds no legacy types, so the mixin can read it
 * whether or not 1.12.2 mods are loaded.
 */
public final class PlayerLivingUpdate1122 {
    /** Set by {@code EventBridge1122}; answers true when a legacy handler cancelled the update (the player's living tick is skipped). */
    public static volatile Predicate<Player> hook;

    private PlayerLivingUpdate1122() {
    }
}
