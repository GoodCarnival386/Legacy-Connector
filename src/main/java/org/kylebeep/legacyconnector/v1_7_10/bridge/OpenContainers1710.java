package org.kylebeep.legacyconnector.v1_7_10.bridge;

import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.inventory.Container;
import legacyconnector.v1_7_10.net.minecraftforge.common.MinecraftForge;
import legacyconnector.v1_7_10.net.minecraftforge.event.entity.player.PlayerOpenContainerEvent;
import net.minecraft.world.entity.player.Player;

/**
 * Whether an open container may stay open: 1.7.10's {@code ForgeHooks.canInteractWith}, asked each tick, let mods answer through
 * {@link PlayerOpenContainerEvent} (a backpack or a remote terminal keeps a far container open).
 */
public final class OpenContainers1710 {
    private OpenContainers1710() {}

    /** @param own the answer so far (the menu's own); it stands when no handler gives one */
    public static boolean mayStayOpen(Player player, boolean own) {
        if (player == null || !MinecraftForge.EVENT_BUS.mcc$hasListeners(PlayerOpenContainerEvent.class)) return own;
        if (!(EntityBridge.wrap(player) instanceof EntityPlayer legacy)) return own;
        Container open = EntityPlayer.mcc$get$openContainer(legacy);
        return open == null ? own : ask(new PlayerOpenContainerEvent(legacy, open), own);
    }

    static boolean ask(PlayerOpenContainerEvent event, boolean own) {
        MinecraftForge.EVENT_BUS.post(event);
        return switch (event.getResult()) {
            case ALLOW -> true;
            case DENY -> false;
            default -> own;
        };
    }
}
