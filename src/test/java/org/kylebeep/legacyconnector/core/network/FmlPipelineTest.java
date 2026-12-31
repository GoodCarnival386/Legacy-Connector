package org.kylebeep.legacyconnector.core.network;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.SimpleChannelInboundHandler;
import io.netty.channel.embedded.EmbeddedChannel;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** A mod's handler before the game's gets the messages of the mods' channels as Forge's packet, and the game gets what it passes on. */
class FmlPipelineTest {
    private final List<Object> game = new ArrayList<>();
    private final EmbeddedChannel channel = new EmbeddedChannel();

    @BeforeEach
    void connection() throws ReflectiveOperationException {
        GameForTests.boot();
        for (String bridge : new String[] {"v1_7_10.bridge.NetworkBridge", "v1_12_2.bridge.NetworkBridge1122"}) Class.forName("org.kylebeep.legacyconnector." + bridge);
        channel.pipeline().addLast("packet_handler", new ChannelInboundHandlerAdapter() {
            @Override
            public void channelRead(ChannelHandlerContext ctx, Object message) {
                game.add(message);
            }
        });
        FmlPipeline.ensure(channel);
    }

    private static ClientboundCustomPayloadPacket message(String family, int discriminator, int... data) {
        byte[] bytes = new byte[data.length];
        for (int i = 0; i < data.length; i++) bytes[i] = (byte) data[i];
        return new ClientboundCustomPayloadPacket(new LegacyPayload(family, "chat", discriminator, bytes));
    }

    /** Keeps the messages of its channel that begin with 1. */
    private final class Keeps1710 extends SimpleChannelInboundHandler<legacyconnector.v1_7_10.net.minecraft.network.Packet> {
        final List<Object> kept = new ArrayList<>();

        Keeps1710() {
            super(false);
        }

        @Override
        protected void channelRead0(ChannelHandlerContext ctx, legacyconnector.v1_7_10.net.minecraft.network.Packet packet) {
            if (packet instanceof legacyconnector.v1_7_10.cpw.mods.fml.common.network.internal.FMLProxyPacket p && p.channel().equals("chat") && p.payload().getByte(0) == 1) kept.add(p);
            else ctx.fireChannelRead(packet);
        }
    }

    @Test
    void aHandlerKeepsItsAnswerAndTheGameGetsTheRest() {
        var keeps = new Keeps1710();
        channel.pipeline().addBefore("packet_handler", "mod", keeps);
        channel.writeInbound(message("1.7.10-fml", 0, 1, 5));
        assertEquals(1, keeps.kept.size());
        assertEquals(List.of(), game);

        var other = message("1.7.10-fml", 0, 2, 5);
        var newer = message("1.12.2-fml", 0, 1, 5);
        channel.writeInbound(other, newer, "anything");
        assertEquals(1, keeps.kept.size());
        assertEquals(3, game.size());
        assertSame(other, game.get(0));
        assertSame(newer, game.get(1));
        assertSame("anything", game.get(2));
    }

    @Test
    void aHandlerPutInLaterStillStandsBeforeTheGame() {
        channel.pipeline().addBefore("packet_handler", "first", new ChannelInboundHandlerAdapter());
        channel.writeInbound(message("1.7.10-fml", 0, 2));
        var keeps = new Keeps1710();
        channel.pipeline().addBefore("packet_handler", "mod", keeps);
        channel.writeInbound(message("1.7.10-fml", 0, 1));
        assertEquals(1, keeps.kept.size());
        assertEquals(1, game.size());
    }

    @Test
    void aMessageWithItsNumberApart() {
        var keeps = new Keeps1710();
        channel.pipeline().addBefore("packet_handler", "mod", keeps);
        channel.writeInbound(message("1.7.10", 1, 7, 8));
        assertArrayEquals(new byte[] {1, 7, 8}, ((legacyconnector.v1_7_10.cpw.mods.fml.common.network.internal.FMLProxyPacket) keeps.kept.get(0)).mcc$bytes());
        var other = message("1.7.10", 300, 7);
        channel.writeInbound(other);
        assertSame(other, game.get(0));
    }

    @Test
    void whatAHandlerPutsInItsPlace() {
        channel.pipeline().addBefore("packet_handler", "mod", new ChannelInboundHandlerAdapter() {
            @Override
            public void channelRead(ChannelHandlerContext ctx, Object message) {
                var p = (legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.internal.FMLProxyPacket) message;
                if (p.payload().getByte(0) == 1) {
                    p.payload().setByte(1, 9);
                    ctx.fireChannelRead(p);
                } else {
                    var own = new legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.internal.FMLProxyPacket(LegacyBuffers.wrap(new byte[] {4}), "other");
                    own.setTarget(p.getTarget());
                    ctx.fireChannelRead(own);
                }
            }
        });
        channel.writeInbound(message("1.12.2-fml", 0, 1, 5), new ServerboundCustomPayloadPacket(new LegacyPayload("1.12.2-fml", "chat", 0, new byte[] {2})));
        var first = (LegacyPayload) ((ClientboundCustomPayloadPacket) game.get(0)).payload();
        assertArrayEquals(new byte[] {1, 9}, first.data());
        var second = (LegacyPayload) ((ServerboundCustomPayloadPacket) game.get(1)).payload();
        assertEquals("other", second.channel());
        assertArrayEquals(new byte[] {4}, second.data());
    }

    @Test
    void withoutAModsHandlerNothingIsMade() {
        var message = message("1.7.10-fml", 0, 1);
        channel.writeInbound(message);
        assertSame(message, game.get(0));
        assertNull(channel.pipeline().get("legacyconnector:packet_handler"));
    }
}
