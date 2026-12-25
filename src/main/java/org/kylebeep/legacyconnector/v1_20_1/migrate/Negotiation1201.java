package org.kylebeep.legacyconnector.v1_20_1.migrate;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executor;
import java.util.concurrent.Future;
import java.util.function.Consumer;
import legacyconnector.v1_20_1.net.minecraftforge.event.entity.player.PlayerNegotiationEvent;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.network.ConfigurationTask;
import net.minecraft.server.network.ServerConfigurationPacketListenerImpl;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.configuration.ICustomConfigurationTask;
import net.neoforged.neoforge.network.event.RegisterConfigurationTasksEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Posts Forge's {@link PlayerNegotiationEvent} as a task of the configuration phase. {@code HandshakeHandler.tickServer} posted it on the server thread at
 * its first tick for a connection and let the player in when every future was done, a failed one with an error in the log ("Error during negotiation").
 */
public final class Negotiation1201 {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Negotiation");
    static final ConfigurationTask.Type TASK = new ConfigurationTask.Type(ResourceLocation.fromNamespaceAndPath("legacyconnector", "player_negotiation"));
    /** Connections asked already: a player sent back to the configuration phase does not log in again. */
    private static final Set<Connection> ASKED = Collections.synchronizedSet(Collections.newSetFromMap(new WeakHashMap<>()));

    private Negotiation1201() {
    }

    public static void register(RegisterConfigurationTasksEvent event) {
        if (!(event.getListener() instanceof ServerConfigurationPacketListenerImpl listener) || !heard() || !ASKED.add(listener.getConnection())) return;
        event.register(new ICustomConfigurationTask() {
            @Override
            public void run(Consumer<CustomPacketPayload> sender) {
                Executor server = listener.getMainThreadEventLoop()::execute;
                ask(listener.getConnection(), listener.getOwner(), NeoForge.EVENT_BUS::post, server, () -> listener.finishCurrentTask(TASK));
            }

            @Override
            public ConfigurationTask.Type type() {
                return TASK;
            }
        });
    }

    private static boolean heard() {
        return org.kylebeep.legacyconnector.v1_20_1.ZombieAid1201.Listeners.any(NeoForge.EVENT_BUS, PlayerNegotiationEvent.class);
    }

    /** Posts the event on the server thread and goes on there when the work handlers enqueued is done. */
    static void ask(Connection connection, GameProfile profile, Consumer<PlayerNegotiationEvent> post, Executor server, Runnable done) {
        server.execute(() -> {
            List<Future<Void>> futures = new ArrayList<>();
            try {
                post.accept(new PlayerNegotiationEvent(connection, profile, futures));
            } catch (RuntimeException | LinkageError e) {
                LOG.error("A listener of the negotiation event failed", e);
            }
            CompletableFuture.allOf(futures.stream().map(Negotiation1201::finished).toArray(CompletableFuture[]::new)).thenRunAsync(done, server);
        });
    }

    /** Completes normally when the future is done, however it ended. */
    private static CompletableFuture<Void> finished(Future<Void> future) {
        if (future instanceof CompletableFuture<Void> c) {
            return c.handle((ok, error) -> {
                if (error != null) LOG.error("Error during negotiation", error);
                return null;
            });
        }
        return CompletableFuture.runAsync(() -> {
            try {
                future.get();
            } catch (ExecutionException e) {
                LOG.error("Error during negotiation", e.getCause());
            } catch (InterruptedException | java.util.concurrent.CancellationException e) {
                LOG.error("Error during negotiation", e);
            }
        });
    }
}
