package legacyconnector.v1_20_1.net.minecraftforge.network.event;

import io.netty.buffer.Unpooled;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;
import legacyconnector.v1_20_1.net.minecraftforge.network.NetworkEvent;
import legacyconnector.v1_20_1.net.minecraftforge.network.RawChannels;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.BusBuilder;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.IEventBus;
import net.minecraft.network.protocol.configuration.ServerConfigurationPacketListener;
import net.minecraft.server.network.ConfigurationTask;
import net.neoforged.neoforge.network.configuration.ICustomConfigurationTask;
import net.neoforged.neoforge.network.event.RegisterConfigurationTasksEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Forge 1.20.1's raw event channel ({@code NetworkRegistry.newEventChannel}): a mod listens to the bytes of a channel by hand and builds its packets with
 * {@code NetworkDirection.buildPacket}. Over NeoForge 1.21.1: one payload type per channel name that carries the raw bytes in both directions; a received
 * payload is posted on the channel's own event bus as {@link NetworkEvent.ClientCustomPayloadEvent} (serverbound: sent by the client) or
 * {@link NetworkEvent.ServerCustomPayloadEvent} (clientbound: sent by the server), on the main thread (NeoForge runs payload handlers there; a listener that wants the old
 * network thread's timing needs nothing more, {@code enqueueWork} runs at once on the main thread).
 * <p>
 * Login payloads: Forge posted {@link NetworkEvent.GatherLoginPayloadsEvent} on every channel while a client logged in and sent what the listeners added,
 * each to the channel it names, where it arrived as {@link NetworkEvent.LoginPayloadEvent}. The configuration phase took the login phase's role, so a
 * configuration task ({@link #registerLoginTasks}) posts the gather event and sends the payloads there; a channel with login listeners is registered for that
 * phase too, and what arrives on it in that phase is posted as {@code LoginPayloadEvent}.
 */
public class EventNetworkChannel {
    private static final List<EventNetworkChannel> CHANNELS = new ArrayList<>();

    private final ResourceLocation name;
    private final String version;
    private final CustomPacketPayload.Type<Payload> type;
    private final IEventBus bus = BusBuilder.builder().build();
    private boolean registered;
    /** Whether a listener of the login events was added: the channel then also carries payloads in the configuration phase. */
    private volatile boolean login;
    /** The login payloads received per connection so far, on this side (the index of the next one). */
    private static final java.util.Map<net.minecraft.network.Connection, int[]> LOGIN_INDEX = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector");

    public EventNetworkChannel(ResourceLocation name) {
        this(name, () -> "1");
    }

    public EventNetworkChannel(ResourceLocation name, Supplier<String> version) {
        this.name = name;
        this.version = version.get();
        this.type = new CustomPacketPayload.Type<>(name);
        RawChannels.register(name, (data, index) -> {
            byte[] bytes = new byte[data.readableBytes()];
            data.getBytes(data.readerIndex(), bytes);
            return new Payload(bytes);
        });
        RawChannels.registerWire(name, Payload::new);
        synchronized (CHANNELS) {
            CHANNELS.add(this);
        }
    }

    public ResourceLocation getName() {
        return name;
    }

    /** The raw bytes of one packet. */
    public final class Payload implements CustomPacketPayload, RawChannels.WireBytes {
        final byte[] data;

        Payload(byte[] data) {
            this.data = data;
        }

        @Override
        public byte[] wireBytes() {
            return data.clone();
        }

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return type;
        }
    }

    /** Called by the runtime on {@link RegisterPayloadHandlersEvent}: registers every event channel created so far. */
    public static void registerAll(RegisterPayloadHandlersEvent event) {
        List<EventNetworkChannel> channels;
        synchronized (CHANNELS) {
            channels = new ArrayList<>(CHANNELS);
        }
        for (EventNetworkChannel c : channels) c.register(event);
    }

    private void register(RegisterPayloadHandlersEvent event) {
        if (registered) return;
        registered = true;
        StreamCodec<FriendlyByteBuf, Payload> codec = StreamCodec.of((buf, p) -> buf.writeBytes(p.data), buf -> {
            byte[] bytes = new byte[buf.readableBytes()];
            buf.readBytes(bytes);
            return new Payload(bytes);
        });
        // only a channel with login listeners is registered for the configuration phase, as SimpleChannel does for its login messages
        var registrar = event.registrar(version).optional();
        if (login) registrar.commonBidirectional(type, codec, this::handle);
        else registrar.playBidirectional(type, codec, this::handle);
    }

    private void handle(Payload payload, IPayloadContext ctx) {
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.wrappedBuffer(payload.data));
        NetworkEvent.Context context = new NetworkEvent.Context(ctx);
        if (ctx.protocol() == net.minecraft.network.ConnectionProtocol.CONFIGURATION) {
            // a login payload (or the answer to one): Forge posted LoginPayloadEvent for both
            net.minecraft.network.Connection connection = ctx.connection();
            int index;
            synchronized (LOGIN_INDEX) {
                index = LOGIN_INDEX.computeIfAbsent(connection, c -> new int[1])[0]++;
            }
            org.kylepitcock.legacyconnector.v1_16_5.migrate.LoginListener1165.dispatching(connection,
                    () -> bus.post(new NetworkEvent.LoginPayloadEvent(buf, context, index)));
            return;
        }
        // Forge names the event after the SENDER: ClientCustomPayloadEvent = sent by the client (arrives at the server), ServerCustomPayloadEvent = sent by the server
        bus.post(ctx.flow().isServerbound() ? new NetworkEvent.ClientCustomPayloadEvent(buf, context) : new NetworkEvent.ServerCustomPayloadEvent(buf, context));
    }

    /** {@code registerObject(this)}: the {@code @SubscribeEvent} methods of the object (static ones for a class) listen to the channel's events. */
    public void registerObject(Object target) {
        bus.register(target);
        if (listensForLogin(target)) loginListenerAdded();
    }

    /** {@code addListener(this::onPacket)}: the listener's event type (client or server payload event) selects the packets it gets. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public <T> void addListener(Consumer<T> eventListener) {
        bus.addListener((Consumer) eventListener);
        Class<?> type = net.jodah.typetools.TypeResolver.resolveRawArgument(Consumer.class, eventListener.getClass());
        if (isLoginEvent(type)) loginListenerAdded();
    }

    /** {@code addGatherListener}: a listener of {@link NetworkEvent.GatherLoginPayloadsEvent}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public <T> void addGatherListener(Consumer<T> eventListener) {
        bus.addListener(NetworkEvent.GatherLoginPayloadsEvent.class, (Consumer) eventListener);
        loginListenerAdded();
    }

    private void loginListenerAdded() {
        if (login) return;
        login = true;
        // the payload types are fixed once NeoForge has registered them (after mod loading); Forge mods add these listeners while they load
        if (registered) LOG.warn("Channel {} got a login listener after the network was set up: its login payloads cannot travel", name);
    }

    static boolean isLoginEvent(Class<?> type) {
        return type != null && (NetworkEvent.GatherLoginPayloadsEvent.class.isAssignableFrom(type) || NetworkEvent.LoginPayloadEvent.class.isAssignableFrom(type));
    }

    /** Whether an object (instance methods) or a class (static methods) given to {@link #registerObject} has a listener of a login event. */
    static boolean listensForLogin(Object target) {
        boolean statics = target instanceof Class<?>;
        for (Class<?> c = statics ? (Class<?>) target : target.getClass(); c != null && c != Object.class; c = c.getSuperclass()) {
            java.lang.reflect.Method[] methods;
            try {
                methods = c.getDeclaredMethods();
            } catch (LinkageError e) {
                continue;
            }
            for (java.lang.reflect.Method m : methods) {
                if (java.lang.reflect.Modifier.isStatic(m.getModifiers()) != statics || m.getParameterCount() != 1) continue;
                if (m.isAnnotationPresent(net.neoforged.bus.api.SubscribeEvent.class) && isLoginEvent(m.getParameterTypes()[0])) return true;
            }
        }
        return false;
    }

    /**
     * Called by the runtime on {@link RegisterConfigurationTasksEvent} (once per connecting client): when any event channel has login listeners, one task
     * gathers the login payloads of every channel and sends them, then finishes at once (answers arrive as {@code LoginPayloadEvent} whenever they come).
     */
    public static void registerLoginTasks(RegisterConfigurationTasksEvent event) {
        List<EventNetworkChannel> login = loginChannels();
        if (!login.isEmpty()) event.register(new LoginTask(event.getListener(), login));
    }

    static List<EventNetworkChannel> loginChannels() {
        List<EventNetworkChannel> login = new ArrayList<>();
        synchronized (CHANNELS) {
            for (EventNetworkChannel c : CHANNELS) if (c.login) login.add(c);
        }
        return login;
    }

    /** Posts the gather event on every channel with login listeners, in creation order (Forge asked its channels in registration order). */
    static List<NetworkEvent.GatherLoginPayloadsEvent.Gathered> gather(List<EventNetworkChannel> channels, boolean isLocal) {
        List<NetworkEvent.GatherLoginPayloadsEvent.Gathered> collected = new ArrayList<>();
        for (EventNetworkChannel c : channels) c.bus.post(new NetworkEvent.GatherLoginPayloadsEvent(collected, isLocal));
        return collected;
    }

    private static final class LoginTask implements ICustomConfigurationTask {
        private static final ConfigurationTask.Type TYPE = new ConfigurationTask.Type("legacyconnector:legacy_login_payloads");
        private final ServerConfigurationPacketListener listener;
        private final List<EventNetworkChannel> channels;

        LoginTask(ServerConfigurationPacketListener listener, List<EventNetworkChannel> channels) {
            this.listener = listener;
            this.channels = channels;
        }

        @Override
        public void run(Consumer<CustomPacketPayload> sender) {
            try {
                for (NetworkEvent.GatherLoginPayloadsEvent.Gathered g : gather(channels, listener.getConnection().isMemoryConnection())) {
                    CustomPacketPayload payload = RawChannels.fromWire(g.channel(), g.data());
                    // a client without the channel (another mod set) gets nothing, as Forge skipped channels the client did not have
                    if (payload == null || !listener.hasChannel(payload.type())) {
                        LOG.debug("Login payload {} on channel {} was not sent: the client has no such channel in the configuration phase", g.context(), g.channel());
                        continue;
                    }
                    sender.accept(payload);
                }
            } catch (RuntimeException e) {
                LOG.warn("Login payloads could not be sent: {}", e.toString());
            } finally {
                listener.finishCurrentTask(TYPE);
            }
        }

        @Override
        public ConfigurationTask.Type type() {
            return TYPE;
        }
    }

    /** Forge 1.20.1's answer from the connection's channel list: whether the other side has this channel (NeoForge negotiates the payload types the same way). */
    public boolean isRemotePresent(net.minecraft.network.Connection manager) {
        return net.neoforged.neoforge.network.registration.NetworkRegistry.hasChannel(manager, null, name);
    }
}
