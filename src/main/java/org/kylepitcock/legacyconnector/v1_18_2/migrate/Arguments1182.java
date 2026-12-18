package org.kylepitcock.legacyconnector.v1_18_2.migrate;

import com.google.gson.JsonObject;
import com.mojang.brigadier.arguments.ArgumentType;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.synchronization.ArgumentTypeInfo;
import net.minecraft.commands.synchronization.ArgumentTypeInfos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.RegisterEvent;

/**
 * Minecraft 1.18.2's {@code ArgumentTypes.register(name, Class, ArgumentSerializer)}: a mod's command argument type. 1.19 moved them to the
 * {@code command_argument_type} registry with an {@code ArgumentTypeInfo} each; the call is queued and registered during NeoForge's
 * {@code RegisterEvent} through {@link Info}, which answers with the mod's own serializer. A call after that event is reported and left out.
 */
public final class Arguments1182 {
    private record Pending(ResourceLocation name, Class<?> type, ArgumentSerializer1182<?> serializer) {}

    private static final List<Pending> PENDING = new ArrayList<>();
    private static final Map<ResourceLocation, ArgumentSerializer1182<?>> LATE_BY_ID = new ConcurrentHashMap<>();
    private static final Map<Class<?>, ResourceLocation> LATE_ID_BY_CLASS = new ConcurrentHashMap<>();
    private static final LateInfo LATE_INFO = new LateInfo();
    private static boolean registered;

    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector/Arguments1182");

    private Arguments1182() {}

    // ---- 1.16 to 1.18's static ArgumentTypes.serialize / deserialize / isTypeRegistered (a mod's argument that holds another argument:
    // ---- CC: Tweaked's RepeatArgumentType). Written as 1.19+ writes an argument node: the type's id in the command_argument_type registry, then its data.

    /** Id written for an argument type no info answers: 1.18.2 wrote an empty name and no data ("will not be sent to client"). */
    static final int UNKNOWN = -1;

    /** {@code ArgumentTypes.serialize(buf, type)}. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void serialize(FriendlyByteBuf buf, ArgumentType<?> type) {
        ArgumentTypeInfo.Template template;
        try {
            template = ArgumentTypeInfos.unpack((ArgumentType) type);
        } catch (RuntimeException e) {
            LOG.error("Could not serialize {} ({}) - will not be sent to client!", type, type == null ? null : type.getClass());
            buf.writeVarInt(UNKNOWN);
            return;
        }
        int id = net.minecraft.core.registries.BuiltInRegistries.COMMAND_ARGUMENT_TYPE.getId(template.type());
        if (id < 0) {
            LOG.error("Could not serialize {} ({}): its argument info is not registered - will not be sent to client!", type, type.getClass());
            buf.writeVarInt(UNKNOWN);
            return;
        }
        buf.writeVarInt(id);
        ((ArgumentTypeInfo) template.type()).serializeToNetwork(template, buf);
    }

    /** {@code ArgumentTypes.deserialize(buf)}: null for a type this side does not know, as 1.18.2 answered. */
    public static ArgumentType<?> deserialize(FriendlyByteBuf buf) {
        int id = buf.readVarInt();
        if (id == UNKNOWN) return null;
        ArgumentTypeInfo<?, ?> info = net.minecraft.core.registries.BuiltInRegistries.COMMAND_ARGUMENT_TYPE.byId(id);
        if (info == null) {
            LOG.warn("Unknown command argument type id {} in a legacy argument", id);
            return null;
        }
        return info.deserializeFromNetwork(buf).instantiate(buildContext());
    }

    /** {@code ArgumentTypes.isTypeRegistered(type)}. */
    public static boolean isTypeRegistered(ArgumentType<?> type) {
        return type != null && ArgumentTypeInfos.isClassRecognized(type.getClass());
    }

    /** The build context a read argument template is made into an argument with: the running game's registries, else the built-in ones. */
    static CommandBuildContext buildContext() {
        net.minecraft.core.HolderLookup.Provider registries = legacyconnector.v1_20_1.ForgeApi1201.registries();
        if (registries == net.minecraft.core.RegistryAccess.EMPTY) {
            registries = net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(net.minecraft.core.registries.BuiltInRegistries.REGISTRY);
        }
        return CommandBuildContext.simple(registries, net.minecraft.world.flag.FeatureFlags.REGISTRY.allFlags());
    }

    public static void install(IEventBus layerBus) {
        layerBus.addListener(Arguments1182::onRegister);
    }

    /** {@code ArgumentTypes.register(String, Class, ArgumentSerializer)}; 1.18.2 read the name as a resource location ("minecraft:" without a namespace). */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static synchronized void register(String name, Class<?> type, ArgumentSerializer1182<?> serializer) {
        ResourceLocation id = ResourceLocation.parse(name);
        // a side-by-side copy's argument types (registered later under the layer): the native build registers its own
        if (org.kylepitcock.legacyconnector.v1_20_1.SideBySideRegistry1201.leaveOut(id)) return;
        if (registered) {
            // 1.16.5-1.18.2 mods commonly call ArgumentTypes.register() during FMLCommonSetupEvent (after RegisterEvent froze registries).
            // Route them through the pre-registered dispatcher ArgumentTypeInfo so ClientboundCommandsPacket serializes them cleanly.
            LATE_BY_ID.put(id, serializer);
            LATE_ID_BY_CLASS.put(type, id);
            ArgumentTypeInfos.registerByClass((Class) type, LATE_INFO);
            return;
        }
        PENDING.add(new Pending(id, type, serializer));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static synchronized void onRegister(RegisterEvent e) {
        if (!e.getRegistryKey().equals(Registries.COMMAND_ARGUMENT_TYPE)) return;
        registered = true;
        e.register(Registries.COMMAND_ARGUMENT_TYPE,
                ResourceLocation.fromNamespaceAndPath("legacyconnector", "late_argument_1182"),
                () -> LATE_INFO);
        for (Pending p : PENDING) {
            Info info = new Info(p.serializer());
            e.register(Registries.COMMAND_ARGUMENT_TYPE, p.name(), () -> info);
            ArgumentTypeInfos.registerByClass((Class) p.type(), info);
        }
        PENDING.clear();
    }

    /** An {@code ArgumentTypeInfo} that keeps the argument itself as its template and lets the 1.18.2 serializer write and read it. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final class Info implements ArgumentTypeInfo<ArgumentType<?>, Info.Template> {
        private final ArgumentSerializer1182 serializer;

        Info(ArgumentSerializer1182<?> serializer) {
            this.serializer = serializer;
        }

        @Override
        public void serializeToNetwork(Template template, FriendlyByteBuf buf) {
            serializer.serializeToNetwork(template.argument, buf);
        }

        @Override
        public Template deserializeFromNetwork(FriendlyByteBuf buf) {
            return new Template((ArgumentType<?>) serializer.deserializeFromNetwork(buf));
        }

        @Override
        public void serializeToJson(Template template, JsonObject json) {
            serializer.serializeToJson(template.argument, json);
        }

        @Override
        public Template unpack(ArgumentType<?> argument) {
            return new Template(argument);
        }

        public final class Template implements ArgumentTypeInfo.Template<ArgumentType<?>> {
            final ArgumentType<?> argument;

            Template(ArgumentType<?> argument) {
                this.argument = argument;
            }

            @Override
            public ArgumentType<?> instantiate(CommandBuildContext context) {
                return argument;
            }

            @Override
            public ArgumentTypeInfo<ArgumentType<?>, ?> type() {
                return Info.this;
            }
        }
    }

    /**
     * Dispatcher {@code ArgumentTypeInfo} pre-registered during {@link RegisterEvent} for 1.16.5–1.18.2 argument types registered later
     * (typically in {@code FMLCommonSetupEvent}). Prefixes the network payload with the argument's {@link ResourceLocation} id and delegates
     * to the mod's own {@link ArgumentSerializer1182}.
     */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static final class LateInfo implements ArgumentTypeInfo<ArgumentType<?>, LateInfo.Template> {
        /** The id, then the mod's data with its length: a side that lacks the type can step over it. */
        @Override
        public void serializeToNetwork(Template template, FriendlyByteBuf buf) {
            buf.writeResourceLocation(template.id);
            FriendlyByteBuf data = new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
            try {
                template.serializer.serializeToNetwork(template.argument, data);
                buf.writeVarInt(data.readableBytes());
                buf.writeBytes(data);
            } finally {
                data.release();
            }
        }

        /**
         * A type this side lacks (a client without the mod that registered it): its data is skipped and the node takes a single word, which the
         * server still parses with its own type. 1.18.2 dropped such a node from the client's command tree (no completion for it either).
         */
        @Override
        public Template deserializeFromNetwork(FriendlyByteBuf buf) {
            ResourceLocation id = buf.readResourceLocation();
            int length = buf.readVarInt();
            ArgumentSerializer1182 serializer = LATE_BY_ID.get(id);
            if (serializer == null) {
                LOG.warn("Command argument type {} is not known here; its node takes a plain word", id);
                buf.skipBytes(length);
                return new Template(id, null, com.mojang.brigadier.arguments.StringArgumentType.word());
            }
            FriendlyByteBuf data = new FriendlyByteBuf(buf.readSlice(length));
            return new Template(id, serializer, (ArgumentType<?>) serializer.deserializeFromNetwork(data));
        }

        @Override
        public void serializeToJson(Template template, JsonObject json) {
            if (template.serializer != null) template.serializer.serializeToJson(template.argument, json);
        }

        @Override
        public Template unpack(ArgumentType<?> argument) {
            ResourceLocation id = LATE_ID_BY_CLASS.get(argument.getClass());
            if (id == null) {
                for (Class<?> c = argument.getClass().getSuperclass(); c != null && id == null; c = c.getSuperclass()) {
                    id = LATE_ID_BY_CLASS.get(c);
                }
            }
            ArgumentSerializer1182 serializer = id != null ? LATE_BY_ID.get(id) : null;
            if (id == null || serializer == null) {
                throw new IllegalStateException("Unregistered late 1.18.2 command argument type: " + argument.getClass().getName());
            }
            return new Template(id, serializer, argument);
        }

        public final class Template implements ArgumentTypeInfo.Template<ArgumentType<?>> {
            final ResourceLocation id;
            final ArgumentSerializer1182 serializer;
            final ArgumentType<?> argument;

            Template(ResourceLocation id, ArgumentSerializer1182 serializer, ArgumentType<?> argument) {
                this.id = id;
                this.serializer = serializer;
                this.argument = argument;
            }

            @Override
            public ArgumentType<?> instantiate(CommandBuildContext context) {
                return argument;
            }

            @Override
            public ArgumentTypeInfo<ArgumentType<?>, ?> type() {
                return LateInfo.this;
            }
        }
    }
}
