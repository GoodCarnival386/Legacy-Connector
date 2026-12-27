package org.kylebeep.legacyconnector.core.network;

import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;

/**
 * Forge 1.7.10 to 1.12.2 kept a handler named {@code fml:packet_handler} right before the game's own {@code packet_handler}, on both ends of a
 * connection, and mods put theirs before or after it by that name. Here a handler of that name passes everything on. The messages going by are
 * today's, so a mod's handler typed for the old packet classes passes them on too; its own channel messages reach the mod the usual way.
 */
public final class FmlPipeline {
    public static final String NAME = "fml:packet_handler";

    private FmlPipeline() {}

    /** Puts the handler in, once; nothing happens while the connection has no channel or no packet handler yet. */
    public static void ensure(Channel channel) {
        if (channel == null) return;
        var pipeline = channel.pipeline();
        synchronized (pipeline) {
            if (pipeline.get(NAME) == null && pipeline.get("packet_handler") != null) {
                pipeline.addBefore("packet_handler", NAME, new ChannelDuplexHandler());
            }
        }
    }
}
