package org.kylepitcock.legacyconnector.v1_6_4.bridge;

import java.util.Map;
import legacyconnector.v1_6_4.net.minecraft.network.packet.Packet10Flying;
import legacyconnector.v1_6_4.net.minecraft.network.packet.Packet11PlayerPosition;
import legacyconnector.v1_6_4.net.minecraft.network.packet.Packet12PlayerLook;
import legacyconnector.v1_6_4.net.minecraft.network.packet.Packet13PlayerLookMove;
import legacyconnector.v1_6_4.net.minecraft.network.packet.Packet15Place;
import legacyconnector.v1_7_10.net.minecraft.network.NetHandlerPlayServer;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemOnPacket;
import net.minecraft.network.protocol.game.ServerboundUseItemPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

/**
 * A 1.6.4 mod's own subclass of the player's connection handler ({@code NetServerHandler}, installed through {@code NetworkListenThread} or
 * {@code player.playerNetServerHandler}) that overrides a packet method gets the packet, as in 1.6.4: when the host handles a movement packet
 * ({@code handleFlying}) or a use / place packet ({@code handlePlace}) of a player whose legacy handler overrides that method, the 1.6.4 packet is
 * built from the host's and passed to the override; the override's {@code super} call (the shim's {@code handleFlying} / {@code handlePlace})
 * runs the host's own handling of the same packet, so code before and after it wraps the real processing (Smart Moving 14.6 batches the
 * movement hunger around it and lifts the eye height of an item used while crawling). An override that never calls {@code super} swallows the
 * packet, as it did in 1.6.4. Players without such a handler never reach the lookup: only handlers whose class overrides a method are tracked.
 */
public final class HandlerOverrides164 {
    private HandlerOverrides164() {}

    /** Server players whose legacy handler overrides a dispatched packet method. */
    private static final Map<ServerPlayer, NetHandlerPlayServer> TRACKED = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());
    private static volatile boolean any;

    private static final ClassValue<Boolean> OVERRIDES_FLYING = overrides("handleFlying", Packet10Flying.class);
    private static final ClassValue<Boolean> OVERRIDES_PLACE = overrides("handlePlace", Packet15Place.class);

    private static ClassValue<Boolean> overrides(String name, Class<?> packet) {
        return new ClassValue<>() {
            @Override
            protected Boolean computeValue(Class<?> type) {
                try {
                    return type.getMethod(name, packet).getDeclaringClass() != NetHandlerPlayServer.class;
                } catch (NoSuchMethodException | LinkageError e) {
                    return false;
                }
            }
        };
    }

    /** The host's handling of the packet an override is running for, consumed by the override's {@code super} call. */
    private static final class Pending {
        final Object packet;
        final Runnable host;
        boolean ran;

        Pending(Object packet, Runnable host) {
            this.packet = packet;
            this.host = host;
        }
    }

    private static final ThreadLocal<Pending> PENDING = new ThreadLocal<>();
    private static final ThreadLocal<Boolean> REENTRY = new ThreadLocal<>();

    /** A player's legacy handler was set: tracked when its class overrides a packet method the host dispatches. */
    public static void track(Object serverPlayer, NetHandlerPlayServer handler) {
        if (!(serverPlayer instanceof ServerPlayer sp)) return;
        if (handler != null && handler.getClass() != NetHandlerPlayServer.class
                && (OVERRIDES_FLYING.get(handler.getClass()) || OVERRIDES_PLACE.get(handler.getClass()))) {
            TRACKED.put(sp, handler);
            any = true;
        } else if (any) {
            TRACKED.remove(sp);
        }
    }

    /** Whether the host is running a packet's own handling from inside a legacy override (the activity hooks fired already). */
    public static boolean reentering() {
        return REENTRY.get() == Boolean.TRUE;
    }

    /** The host's movement handler: true when a legacy override took the packet (the host's handling ran inside its super call, or not at all). */
    public static boolean move(ServerPlayer player, ServerGamePacketListenerImpl listener, ServerboundMovePlayerPacket packet) {
        NetHandlerPlayServer handler = handlerFor(player);
        if (handler == null || !OVERRIDES_FLYING.get(handler.getClass())) return false;
        double x = packet.getX(player.getX()), y = packet.getY(player.getY()), z = packet.getZ(player.getZ());
        float yaw = packet.getYRot(player.getYRot()), pitch = packet.getXRot(player.getXRot());
        boolean ground = packet.isOnGround();
        Packet10Flying legacy;
        if (packet.hasPosition() && packet.hasRotation()) legacy = new Packet13PlayerLookMove(x, y, y + 1.62D, z, yaw, pitch, ground);
        else if (packet.hasPosition()) legacy = new Packet11PlayerPosition(x, y, y + 1.62D, z, ground);
        else if (packet.hasRotation()) legacy = new Packet12PlayerLook(yaw, pitch, ground);
        else legacy = new Packet10Flying(ground);
        dispatch(legacy, () -> listener.handleMovePlayer(packet), () -> handler.handleFlying(legacy));
        return true;
    }

    /** The host's use-item handler (1.6.4 place packet, direction 255). */
    public static boolean use(ServerPlayer player, ServerGamePacketListenerImpl listener, ServerboundUseItemPacket packet) {
        NetHandlerPlayServer handler = handlerFor(player);
        if (handler == null || !OVERRIDES_PLACE.get(handler.getClass())) return false;
        Packet15Place legacy = new Packet15Place(-1, -1, -1, 255, handler.playerEntity == null ? null : handler.playerEntity.getCurrentEquippedItem(), 0, 0, 0);
        dispatch(legacy, () -> listener.handleUseItem(packet), () -> handler.handlePlace(legacy));
        return true;
    }

    /** The host's use-item-on-block handler (1.6.4 place packet with the block's side and the hit offsets). */
    public static boolean useOn(ServerPlayer player, ServerGamePacketListenerImpl listener, ServerboundUseItemOnPacket packet) {
        NetHandlerPlayServer handler = handlerFor(player);
        if (handler == null || !OVERRIDES_PLACE.get(handler.getClass())) return false;
        var hit = packet.getHitResult();
        var pos = hit.getBlockPos();
        var at = hit.getLocation();
        Packet15Place legacy = new Packet15Place(pos.getX(), pos.getY(), pos.getZ(), hit.getDirection().get3DDataValue(),
                handler.playerEntity == null ? null : handler.playerEntity.getCurrentEquippedItem(),
                (float) (at.x - pos.getX()), (float) (at.y - pos.getY()), (float) (at.z - pos.getZ()));
        dispatch(legacy, () -> listener.handleUseItemOn(packet), () -> handler.handlePlace(legacy));
        return true;
    }

    /** The shim's {@code handleFlying} / {@code handlePlace} (an override's super call): the host's handling of the packet being dispatched. */
    public static void superCall(Object packet) {
        Pending p = PENDING.get();
        if (p == null || p.packet != packet || p.ran) return; // called with a packet of the mod's own: the host never received it
        p.ran = true;
        Boolean before = REENTRY.get();
        REENTRY.set(Boolean.TRUE);
        try {
            p.host.run();
        } finally {
            REENTRY.set(before);
        }
    }

    private static NetHandlerPlayServer handlerFor(ServerPlayer player) {
        if (!any || player == null || reentering() || !player.server.isSameThread()) return null; // the network-thread pass moves itself over
        return TRACKED.get(player);
    }

    /** Whether a handler class overrides the movement packet method (tests). */
    static boolean overridesFlying(Class<?> type) {
        return OVERRIDES_FLYING.get(type);
    }

    /** Package-private for tests: the override runs with the host's handling pending for its super call. */
    static void dispatch(Object legacy, Runnable host, Runnable override) {
        Pending before = PENDING.get();
        Pending now = new Pending(legacy, host);
        PENDING.set(now);
        try {
            override.run();
        } catch (RuntimeException | LinkageError e) {
            // a failing override must not cost the player the packet: the host handles it once, as if the override were not there
            org.slf4j.LoggerFactory.getLogger("Legacy Connector").warn("A legacy connection handler's packet override failed: {}", e.toString());
            if (!now.ran) superCall(legacy);
        } finally {
            PENDING.set(before);
        }
    }
}
