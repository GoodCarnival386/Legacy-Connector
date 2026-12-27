package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import java.util.EnumMap;
import legacyconnector.v1_7_10.cpw.mods.fml.common.network.FMLEmbeddedChannel;
import legacyconnector.v1_7_10.cpw.mods.fml.common.network.FMLOutboundHandler;
import legacyconnector.v1_7_10.cpw.mods.fml.common.network.handshake.NetworkDispatcher;
import legacyconnector.v1_7_10.cpw.mods.fml.relauncher.Side;
import org.junit.jupiter.api.Test;

/** While the handshake event runs, the channel names the connection's dispatcher as the outbound target's argument (a library casts it). */
class HandshakeDispatcher1710Test {
    @Test
    void handshakeHandlersFindTheDispatcher() {
        Object[] seen = new Object[1];
        var channel = new FMLEmbeddedChannel("handshake-target-test", Side.SERVER, new ChannelInboundHandlerAdapter() {
            @Override
            public void userEventTriggered(ChannelHandlerContext ctx, Object event) {
                seen[0] = ctx.channel().attr(FMLOutboundHandler.FML_MESSAGETARGETARGS).get();
            }
        });
        var channels = new EnumMap<Side, FMLEmbeddedChannel>(Side.class);
        channels.put(Side.SERVER, channel);
        FmlChannelBridge.register("handshake-target-test", channels);
        var dispatcher = new NetworkDispatcher(null);

        FmlChannelBridge.fireHandshake(Side.SERVER, dispatcher, null);

        assertSame(dispatcher, seen[0]);
        assertNull(channel.attr(FMLOutboundHandler.FML_MESSAGETARGETARGS).get());
    }
}
