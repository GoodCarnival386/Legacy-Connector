package org.kylebeep.legacyconnector.core.network;

import com.google.common.collect.MapMaker;
import io.netty.channel.Channel;
import io.netty.channel.ChannelDuplexHandler;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelInboundHandlerAdapter;
import io.netty.channel.ChannelPipeline;
import java.util.Arrays;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;

/**
 * Forge 1.7.10 to 1.12.2 kept a handler named {@code fml:packet_handler} right before the game's own {@code packet_handler}, on both ends of a
 * connection, and mods put theirs before or after it by that name. The one here does with the message of a mod's channel what Forge's did: the handlers
 * a mod put between the two get it as an {@code FMLProxyPacket}, on the network's thread, and may keep it. What they pass on goes the usual way. Every
 * other message going by is today's, so a handler typed for the old packet classes passes it on too.
 */
public final class FmlPipeline {
    public static final String NAME = "fml:packet_handler";
    private static final String GAME = "packet_handler", BACK = "legacyconnector:packet_handler";

    private FmlPipeline() {}

    /** One version's {@code FMLProxyPacket}. */
    public interface Form {
        Object packet(Channel channel, boolean toClient, String name, byte[] data);

        /** What is left to read in a packet of this version, or null for anything else. */
        byte[] data(Object packet);

        LegacyPayload payload(Object packet);

        boolean toClient(Object packet);
    }

    /** {@code discriminated}: the payloads of this family have the first byte of the message apart. */
    private record Family(Form form, boolean discriminated) {}

    private static final Map<String, Family> FAMILIES = new ConcurrentHashMap<>();

    public static void form(String family, boolean discriminated, Form form) {
        FAMILIES.put(family, new Family(form, discriminated));
    }

    /** Puts the handler in, once; nothing happens while the connection has no channel or no packet handler yet. */
    public static void ensure(Channel channel) {
        if (channel == null) return;
        var pipeline = channel.pipeline();
        synchronized (pipeline) {
            if (pipeline.get(NAME) == null && pipeline.get(GAME) != null) {
                pipeline.addBefore(GAME, NAME, new Forth());
            }
        }
    }

    /** A message as it came, for the packet the mods' handlers were given for it. */
    private record Sent(Object message, LegacyPayload payload, byte[] data) {}

    private static final class Forth extends ChannelDuplexHandler {
        /** By identity; a packet that a handler keeps is forgotten with it. */
        private final Map<Object, Sent> sent = new MapMaker().weakKeys().makeMap();

        @Override
        public void channelRead(ChannelHandlerContext ctx, Object message) throws Exception {
            var payload = message instanceof ClientboundCustomPayloadPacket c ? c.payload() : message instanceof ServerboundCustomPayloadPacket s ? s.payload() : null;
            Object packet = payload instanceof LegacyPayload p ? packet(ctx, message, p) : null;
            ctx.fireChannelRead(packet == null ? message : packet);
        }

        private Object packet(ChannelHandlerContext ctx, Object message, LegacyPayload payload) {
            Family family = FAMILIES.get(payload.version());
            if (family == null || !between(ctx.pipeline())) return null;
            byte[] data = payload.data();
            if (family.discriminated) {
                data = new byte[payload.data().length + 1];
                data[0] = (byte) payload.discriminator();
                System.arraycopy(payload.data(), 0, data, 1, payload.data().length);
            }
            Object packet = family.form.packet(ctx.channel(), message instanceof ClientboundCustomPayloadPacket, payload.channel(), data);
            sent.put(packet, new Sent(message, payload, data));
            return packet;
        }

        /** Whether a mod's handler stands between this one and the game's; {@link Back} is the last of them then, wherever the mod put its own. */
        private boolean between(ChannelPipeline pipeline) {
            boolean after = false, others = false;
            Object last = null;
            for (var e : pipeline) {
                if (e.getValue() == this) {
                    after = true;
                } else if (after) {
                    if (e.getKey().equals(GAME)) break;
                    last = e.getValue();
                    others |= !(last instanceof Back);
                }
            }
            if (others && !(last instanceof Back)) {
                if (pipeline.get(BACK) != null) pipeline.remove(BACK);
                pipeline.addBefore(GAME, BACK, new Back(sent));
            }
            return others;
        }
    }

    /** Hands the game its own message again for the packet that came through. */
    private static final class Back extends ChannelInboundHandlerAdapter {
        private final Map<Object, Sent> sent;

        Back(Map<Object, Sent> sent) {
            this.sent = sent;
        }

        @Override
        public void channelRead(ChannelHandlerContext ctx, Object message) {
            ctx.fireChannelRead(message(message));
        }

        private Object message(Object packet) {
            Sent was = sent.remove(packet);
            for (Family family : FAMILIES.values()) {
                byte[] data = family.form.data(packet);
                if (data == null) continue;
                if (was != null && Arrays.equals(was.data, data)) return was.message;
                // a mod read from it, wrote to it or passes on one of its own
                LegacyPayload now;
                if (was == null) now = family.form.payload(packet);
                else if (!FAMILIES.get(was.payload.version()).discriminated) now = new LegacyPayload(was.payload.version(), was.payload.channel(), 0, data);
                else if (data.length == 0) return was.message;
                else now = new LegacyPayload(was.payload.version(), was.payload.channel(), data[0] == (byte) was.payload.discriminator() ? was.payload.discriminator() : data[0] & 255,
                            Arrays.copyOfRange(data, 1, data.length));
                boolean toClient = was == null ? family.form.toClient(packet) : was.message instanceof ClientboundCustomPayloadPacket;
                return toClient ? new ClientboundCustomPayloadPacket(now) : new ServerboundCustomPayloadPacket(now);
            }
            return packet;
        }
    }
}
