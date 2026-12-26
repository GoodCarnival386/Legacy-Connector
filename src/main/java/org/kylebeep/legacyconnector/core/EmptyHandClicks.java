package org.kylebeep.legacyconnector.core;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;

/**
 * A right click with an empty hand on a block that took nothing. 1.7.10's client went on to post RIGHT_CLICK_AIR for it; NeoForge posts
 * nothing after the block, so {@code EmptyHandClickMixin} tells of the end of the client's block click here.
 */
public final class EmptyHandClicks {
    private static final List<Consumer<Player>> LISTENERS = new CopyOnWriteArrayList<>();

    private EmptyHandClicks() {}

    public static void add(Consumer<Player> listener) {
        LISTENERS.add(listener);
    }

    /** Whether the old client went on to the air click after this. */
    public static boolean wentOn(boolean mainHand, boolean emptyHand, boolean spectator, boolean consumed) {
        return mainHand && emptyHand && !spectator && !consumed;
    }

    public static void afterBlock(Player player, InteractionHand hand, InteractionResult result) {
        if (LISTENERS.isEmpty() || player == null
                || !wentOn(hand == InteractionHand.MAIN_HAND, player.getItemInHand(hand).isEmpty(), player.isSpectator(), result.consumesAction())) return;
        for (Consumer<Player> listener : LISTENERS) listener.accept(player);
    }
}
