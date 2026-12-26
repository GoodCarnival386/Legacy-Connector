package legacyconnector.v1_20_1.net.minecraftforge.event.entity.player;

import com.mojang.authlib.GameProfile;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import net.minecraft.network.Connection;
import net.neoforged.bus.api.Event;

/**
 * Forge 1.18.2 to 1.20.1's "a player is logging in" event: on the server's game bus, once per connection, before the player exists; the login waits for
 * the work a handler enqueues. NeoForge kept the class and posts it nowhere. The layer posts this one when the connection is configured
 * ({@code Negotiation1201}).
 */
public class PlayerNegotiationEvent extends Event {
    private final Connection connection;
    private final GameProfile profile;
    private final List<Future<Void>> futures;

    public PlayerNegotiationEvent(Connection connection, GameProfile profile, List<Future<Void>> futures) {
        this.connection = connection;
        this.profile = profile;
        this.futures = futures;
    }

    /** Work done beside the server thread, which the login waits for. */
    public void enqueueWork(Runnable runnable) {
        enqueueWork(CompletableFuture.runAsync(runnable));
    }

    /** Work the login waits for. */
    public void enqueueWork(Future<Void> future) {
        futures.add(future);
    }

    public Connection getConnection() {
        return connection;
    }

    public GameProfile getProfile() {
        return profile;
    }
}
