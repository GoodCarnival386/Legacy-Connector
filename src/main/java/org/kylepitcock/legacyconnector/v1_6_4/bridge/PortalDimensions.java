package org.kylepitcock.legacyconnector.v1_6_4.bridge;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import legacyconnector.v1_7_10.net.minecraft.world.WorldProvider;
import legacyconnector.v1_7_10.net.minecraftforge.common.DimensionManager;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.DimensionBridge;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.EntityBridge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Dimensions of 1.0 to 1.2.5 mods that knew no server: a client library kept a table from a number to a provider class ({@code DimensionBase.providerMap}) and its portal
 * replaced the client's world. The loader ({@code DimensionTables}) calls {@link #register} where the table is filled and {@link #use} for the portal, so the
 * dimension is one of the server's, like a Forge mod's, and the server moves the player.
 */
public final class PortalDimensions {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Dimensions");
    private static final Set<String> WARNED = ConcurrentHashMap.newKeySet();

    private PortalDimensions() {}

    /** A table entry: number and provider class. The three dimensions of the game itself stay the game's. */
    public static void register(int number, Class<?> provider) {
        if (number >= -1 && number <= 1 || provider == null || !WorldProvider.class.isAssignableFrom(provider)) return;
        if (DimensionManager.mcc$modDimensions().containsValue(provider)) return;
        try {
            if (!DimensionManager.registerProviderType(number, provider, false)) {
                LOG.warn("Dimension {} of {} is not registered: the number is taken", number, provider.getName());
                return;
            }
            DimensionManager.registerDimension(number, number);
            LOG.info("Dimension {} ({}) is registered on the server", number, provider.getSimpleName());
        } catch (RuntimeException | LinkageError e) {
            LOG.warn("Dimension {} of {} could not be registered: {}", number, provider.getName(), e.toString());
        }
    }

    /** The dimension a provider class is registered for (its own field may name another one), else {@code otherwise}. */
    public static int idOf(Class<?> provider, int otherwise) {
        if (provider == null) return otherwise;
        for (var e : DimensionManager.mcc$modDimensions().entrySet()) if (e.getValue() == provider) return e.getKey();
        return otherwise;
    }

    /** The library's portal: to the dimension, or back to the overworld from it. Client thread. */
    public static void use(int number, Class<?> provider) {
        Client.use(idOf(provider, number));
    }

    /** Sends the client's own player to a dimension. Client thread. */
    public static void travel(int dimension) {
        Client.travel(dimension);
    }

    /** A portal block asks every tick the player stands in it. */
    private static void warnOnce(String text) {
        if (WARNED.add(text)) LOG.warn(text);
    }

    private static final class Client {
        static void use(int dimension) {
            var level = net.minecraft.client.Minecraft.getInstance().level;
            if (level == null) return;
            travel(WorldProvider.mcc$internalId(level.dimension()) == dimension ? 0 : dimension);
        }

        static void travel(int dimension) {
            var game = net.minecraft.client.Minecraft.getInstance();
            if (game.player == null) return;
            var server = game.getSingleplayerServer();
            if (server == null) {
                warnOnce("A mod asked for dimension " + dimension + " on the client of a remote server, which alone can move the player: ignored");
                return;
            }
            java.util.UUID id = game.player.getUUID();
            server.execute(() -> {
                var player = server.getPlayerList().getPlayer(id);
                if (player == null || !player.isAlive()) return;
                var target = DimensionBridge.level(server, dimension);
                if (target == null) {
                    warnOnce("A mod sent the player to dimension " + dimension + ", which is registered nowhere: the player stays");
                    return;
                }
                if (target != player.serverLevel()) EntityBridge.travelToDimension(EntityBridge.wrap(player), dimension);
            });
        }
    }
}
