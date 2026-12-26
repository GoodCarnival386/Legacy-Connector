package org.kylebeep.legacyconnector.v1_7_10.bridge;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import org.kylebeep.legacyconnector.v1_6_4.bridge.Mc125Host;
import org.kylebeep.legacyconnector.v1_7_10.adapter.ItemCallbacks;
import org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyItemHolder;

/**
 * Forge 1.7.10's {@code Item.onBlockStartBreak} on the client: its {@code PlayerControllerMP.onPlayerDestroyBlock} asked the held item before anything else
 * and left the block alone on a yes, so a weapon that breaks no blocks never showed one gone, and an area tool cleared its area at once. The server asks for
 * itself ({@link EventBridge1710}). {@code StartBreak1122} is the same for 1.12.2.
 */
public final class StartBreak1710 {
    /** The item's own code breaks more blocks on the client: they are no new start. */
    private static final ThreadLocal<Boolean> ASKING = ThreadLocal.withInitial(() -> false);

    private StartBreak1710() {}

    /** Whether the item in the player's hand keeps the client from breaking the block. */
    public static boolean cancels(Player player, BlockPos pos) {
        var stack = player.getMainHandItem();
        if (stack.isEmpty() || !(stack.getItem() instanceof LegacyItemHolder holder)
                || !(holder.legacyItem() instanceof legacyconnector.v1_7_10.net.minecraft.item.Item item) || Mc125Host.singleWorld(item) || ASKING.get()) return false;
        ASKING.set(true);
        try {
            return ItemCallbacks.blockStartBreak(item, stack, pos, player);
        } finally {
            ASKING.set(false);
        }
    }
}
