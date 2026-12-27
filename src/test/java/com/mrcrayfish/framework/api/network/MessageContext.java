package com.mrcrayfish.framework.api.network;

import java.util.Optional;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.world.entity.player.Player;

/** The shape of Framework 0.13's class, as far as the layer calls it; only the tests see it. */
public abstract class MessageContext {
    public abstract PacketFlow getFlow();

    public abstract Optional<Player> getPlayer();

    public abstract void execute(Runnable task);
}
