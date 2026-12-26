package org.kylebeep.legacyconnector.core;

import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent.LeftClickBlock.Action;

/**
 * Which of NeoForge's left-click posts the old Forge had. NeoForge posts LeftClickBlock when the click starts, when it is aborted, when
 * the block is done, and on the client once a tick while the button is held; 1.7.10 and 1.12.2 posted their event only for the start of a
 * click (1.7.10 on the server alone, 1.12.2 on both sides).
 */
public final class LeftClicks {
    private LeftClicks() {}

    public static boolean posted1710(Action action, boolean clientSide) {
        return action == Action.START && !clientSide;
    }

    public static boolean posted1122(Action action) {
        return action == Action.START;
    }
}
