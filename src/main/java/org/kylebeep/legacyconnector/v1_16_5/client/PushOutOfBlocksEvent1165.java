package org.kylebeep.legacyconnector.v1_16_5.client;

import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.ICancellableEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * Forge's {@code PlayerSPPushOutOfBlocksEvent} (until 1.16.5): posted before the local player is pushed out of blocks; cancelled, the player is not
 * ({@code LocalPlayerPushOut1165Mixin}). The box and height a listener sets are kept for later listeners only: the game takes the player's own.
 */
public class PushOutOfBlocksEvent1165 extends PlayerEvent implements ICancellableEvent {
    private AABB box;
    private double minY;

    public PushOutOfBlocksEvent1165(Player player) {
        super(player);
        box = player.getBoundingBox();
        minY = player.getY();
    }

    /** Forge 26 to 28: a mod that moves the player itself posts the event with the box it will push. */
    public PushOutOfBlocksEvent1165(Player player, AABB box) {
        this(player);
        this.box = box;
    }

    public Player getPlayer() {
        return getEntity();
    }

    /** Forge 28 to 30. */
    public AABB getEntityBoundingBox() {
        return box;
    }

    public void setEntityBoundingBox(AABB box) {
        this.box = box;
    }

    /** Forge 31 to 36. */
    public double getMinY() {
        return minY;
    }

    public void setMinY(double minY) {
        this.minY = minY;
    }
}
