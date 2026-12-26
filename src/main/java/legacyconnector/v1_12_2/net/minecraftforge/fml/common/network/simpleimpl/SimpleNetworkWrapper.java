package legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.simpleimpl;

import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.FMLEmbeddedChannel;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.FMLOutboundHandler;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.network.NetworkRegistry;
import legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.Side;
import org.kylebeep.legacyconnector.v1_12_2.bridge.NetworkBridge1122;

/** A legacy message channel over the shared modern payload. */
public class SimpleNetworkWrapper {
    private final NetworkBridge1122.Channel channel;
    private final String mcc$name;

    public SimpleNetworkWrapper(String channelName) {
        this.channel = NetworkBridge1122.channel(channelName);
        this.mcc$name = channelName;
    }

    // ---- Forge's own insides, private there: a subclass that builds on them (Pixelmon swaps the codec in the pipelines and adds its handlers after it)
    // gets both sides' pipelines, and from then on its messages travel through them.

    private record Registered(IMessageHandler<?, ?> handler, Class<? extends IMessage> type, int discriminator, Side side) {}

    private final java.util.List<Registered> mcc$registered = new java.util.ArrayList<>();
    private java.util.EnumMap<Side, FMLEmbeddedChannel> mcc$channels;
    private SimpleIndexedCodec mcc$codec;

    private synchronized java.util.EnumMap<Side, FMLEmbeddedChannel> mcc$pipelines() {
        if (mcc$channels == null) {
            mcc$codec = new SimpleIndexedCodec();
            mcc$channels = NetworkRegistry.INSTANCE.newChannel(mcc$name, mcc$codec);
            mcc$registered.forEach(this::mcc$pipe);
        }
        return mcc$channels;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private void mcc$pipe(Registered r) {
        mcc$codec.addDiscriminator(r.discriminator(), r.type());
        FMLEmbeddedChannel piped = mcc$channels.get(r.side());
        String codec = piped.findChannelHandlerNameForType(SimpleIndexedCodec.class);
        piped.pipeline().addAfter(codec, null, new SimpleChannelHandlerWrapper((IMessageHandler) r.handler(), r.side(), r.type()));
    }

    /** Whether the messages go through the pipelines: those of a subclass that asked for them. Someone who only looks at a channel changes nothing. */
    private boolean mcc$piped() {
        return mcc$channels != null && getClass() != SimpleNetworkWrapper.class;
    }

    private void mcc$write(Side from, FMLOutboundHandler.OutboundTarget target, Object args, IMessage message) {
        FMLEmbeddedChannel out = mcc$channels.get(from);
        out.attr(FMLOutboundHandler.FML_MESSAGETARGET).set(target);
        if (args != null) out.attr(FMLOutboundHandler.FML_MESSAGETARGETARGS).set(args);
        out.writeAndFlush(message).addListener(io.netty.channel.ChannelFutureListener.FIRE_EXCEPTION_ON_FAILURE);
    }

    public static java.util.EnumMap<Side, FMLEmbeddedChannel> mcc$get$channels(SimpleNetworkWrapper w) {
        return w.mcc$pipelines();
    }

    public static SimpleIndexedCodec mcc$get$packetCodec(SimpleNetworkWrapper w) {
        w.mcc$pipelines();
        return w.mcc$codec;
    }

    public static void mcc$set$packetCodec(SimpleNetworkWrapper w, SimpleIndexedCodec codec) {
        w.mcc$codec = codec;
    }

    public static Class<?> mcc$get$defaultChannelPipeline() {
        return io.netty.channel.DefaultChannelPipeline.class;
    }

    /** Netty's private way to name a handler, which Forge called too. */
    public static java.lang.reflect.Method mcc$get$generateName() {
        try {
            var m = io.netty.channel.DefaultChannelPipeline.class.getDeclaredMethod("generateName", io.netty.channel.ChannelHandler.class);
            org.kylebeep.legacyconnector.compat.jdk.ReflectionCompat.setAccessible(m, true);
            return m;
        } catch (NoSuchMethodException e) {
            throw new IllegalStateException(e);
        }
    }

    public <REQ extends IMessage, REPLY extends IMessage> void registerMessage(Class<? extends IMessageHandler<REQ, REPLY>> handlerClass,
            Class<REQ> messageType, int discriminator, Side side) {
        try {
            var ctor = handlerClass.getDeclaredConstructor();
            ctor.setAccessible(true);
            registerMessage(ctor.newInstance(), messageType, discriminator, side);
        } catch (ReflectiveOperationException e) {
            throw new RuntimeException("Cannot instantiate message handler " + handlerClass.getName(), e);
        }
    }

    public <REQ extends IMessage, REPLY extends IMessage> void registerMessage(IMessageHandler<? super REQ, ? extends REPLY> handler,
            Class<REQ> messageType, int discriminator, Side side) {
        channel.register(discriminator, messageType, handler, side);
        synchronized (this) {
            Registered r = new Registered(handler, messageType, discriminator, side);
            mcc$registered.add(r);
            if (mcc$channels != null) mcc$pipe(r);
        }
    }

    public void sendToAll(IMessage message) {
        if (mcc$piped()) mcc$write(Side.SERVER, FMLOutboundHandler.OutboundTarget.ALL, null, message);
        else channel.sendToAll(message);
    }

    public void sendTo(IMessage message, EntityPlayerMP player) {
        if (mcc$piped()) mcc$write(Side.SERVER, FMLOutboundHandler.OutboundTarget.PLAYER, player, message);
        else channel.sendTo(message, player.mcc$serverPlayer());
    }

    public void sendToAllAround(IMessage message, NetworkRegistry.TargetPoint point) {
        if (mcc$piped()) mcc$write(Side.SERVER, FMLOutboundHandler.OutboundTarget.ALLAROUNDPOINT, point, message);
        else channel.sendToAllAround(message, point.dimension, point.x, point.y, point.z, point.range);
    }

    public void sendToDimension(IMessage message, int dimensionId) {
        if (mcc$piped()) mcc$write(Side.SERVER, FMLOutboundHandler.OutboundTarget.DIMENSION, dimensionId, message);
        else channel.sendToDimension(message, dimensionId);
    }

    public void sendToAllTracking(IMessage message, NetworkRegistry.TargetPoint point) {
        if (mcc$piped()) mcc$write(Side.SERVER, FMLOutboundHandler.OutboundTarget.TRACKING_POINT, point, message);
        else channel.sendToAllTracking(message, point.dimension, point.x, point.z);
    }

    public void sendToAllTracking(IMessage message, legacyconnector.v1_12_2.net.minecraft.entity.Entity entity) {
        if (mcc$piped()) mcc$write(Side.SERVER, FMLOutboundHandler.OutboundTarget.TRACKING_ENTITY, entity, message);
        else channel.sendToAllTracking(message, entity == null ? null : entity.mcc$modern());
    }

    /** The message as a vanilla packet, for mods that send it through a connection themselves. */
    public legacyconnector.v1_12_2.net.minecraft.network.Packet<?> getPacketFrom(IMessage message) {
        if (mcc$piped()) return mcc$channels.get(Side.SERVER).generatePacketFrom(message);
        net.minecraft.network.protocol.Packet<?> modern = channel.packet(message);
        return new legacyconnector.v1_12_2.net.minecraft.network.Packet<legacyconnector.v1_12_2.net.minecraft.network.INetHandler>() {
            @Override
            public void readPacketData(legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer buf) {
            }

            @Override
            public void writePacketData(legacyconnector.v1_12_2.net.minecraft.network.PacketBuffer buf) {
            }

            @Override
            public void processPacket(legacyconnector.v1_12_2.net.minecraft.network.INetHandler handler) {
            }

            @Override
            public net.minecraft.network.protocol.Packet<?> mcc$modern() {
                return modern;
            }
        };
    }

    public void sendToServer(IMessage message) {
        if (mcc$piped()) mcc$write(Side.CLIENT, FMLOutboundHandler.OutboundTarget.TOSERVER, null, message);
        else channel.sendToServer(message);
    }
}
