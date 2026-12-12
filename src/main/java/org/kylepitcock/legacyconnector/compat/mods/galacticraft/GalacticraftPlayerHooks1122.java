package org.kylepitcock.legacyconnector.compat.mods.galacticraft;

import java.lang.reflect.Method;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityMountEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.EntityBridge1122;
import org.kylepitcock.legacyconnector.v1_12_2.entity.Host1122;

/**
 * Galacticraft Legacy (1.12.2) reaches the player through its own coremod, which swaps the game's player classes for ones that call back
 * into {@code IPlayerServer}/{@code IPlayerClient} (the mod's {@code PlayerServer}): that coremod patches Minecraft classes, which this layer
 * replaces, so those calls never happen. The two that matter for play are rebuilt here, keyed by the mod's own classes (nothing happens
 * unless they are present):
 * <ul>
 *   <li>{@code dismountEntity}: a rocket or lander that answers {@code IIgnoreShift.shouldIgnoreShiftExit()} keeps the sneak key for its own
 *       controls (descend); the native sneak-to-dismount is cancelled for it.</li>
 *   <li>{@code move}: on the Moon the player leaves footprints; the mod's {@code GCPlayerHandler.updateFeet(player, dx, dz)} is called with the
 *       player's horizontal movement of the tick.</li>
 * </ul>
 */
public final class GalacticraftPlayerHooks1122 {
    private static final String IGNORE_SHIFT = "micdoodle8.mods.galacticraft.api.entity.IIgnoreShift";
    private static final String HANDLER = "micdoodle8.mods.galacticraft.core.entities.player.GCPlayerHandler";
    private static final String MOON = "micdoodle8.mods.galacticraft.core.dimension.WorldProviderMoon";
    private static final Map<UUID, double[]> LAST = new ConcurrentHashMap<>();
    private static boolean registered;
    private static volatile Method updateFeet;
    private static volatile boolean updateFeetMissing;

    private GalacticraftPlayerHooks1122() {}

    public static synchronized void register() {
        if (registered) return;
        registered = true;
        NeoForge.EVENT_BUS.addListener(GalacticraftPlayerHooks1122::onMount);
        NeoForge.EVENT_BUS.addListener(GalacticraftPlayerHooks1122::onPlayerTick);
    }

    private static boolean named(Class<?> type, String name) {
        for (Class<?> c = type; c != null; c = c.getSuperclass()) {
            if (c.getName().equals(name)) return true;
            for (Class<?> i : c.getInterfaces()) if (named(i, name)) return true;
        }
        return false;
    }

    private static void onMount(EntityMountEvent event) {
        if (event.isMounting() || !(event.getEntityMounting() instanceof Player player) || !player.isShiftKeyDown()) return;
        Entity vehicle = event.getEntityBeingMounted();
        if (!(vehicle instanceof Host1122 host) || vehicle.isRemoved() || !player.isAlive()) return;
        Object legacy = host.mcc$legacy();
        if (legacy == null || !named(legacy.getClass(), IGNORE_SHIFT) || !sneakDismount()) return;
        try {
            Method m = legacy.getClass().getMethod("shouldIgnoreShiftExit");
            if (Boolean.TRUE.equals(m.invoke(legacy))) event.setCanceled(true);
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            // the vehicle keeps the native behaviour
        }
    }

    /** The native sneak dismount runs from Player.rideTick; the mod's own dismounts (and death, teleports) come from elsewhere. */
    private static boolean sneakDismount() {
        return StackWalker.getInstance(StackWalker.Option.RETAIN_CLASS_REFERENCE).walk(frames -> frames.limit(12)
                .anyMatch(frame -> frame.getMethodName().equals("rideTick") && Player.class.isAssignableFrom(frame.getDeclaringClass())));
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || updateFeetMissing) return;
        double[] last = LAST.get(player.getUUID());
        double x = player.getX(), z = player.getZ();
        if (last == null) {
            LAST.put(player.getUUID(), new double[] {x, z});
            return;
        }
        double dx = x - last[0], dz = z - last[1];
        last[0] = x;
        last[1] = z;
        if (dx == 0.0 && dz == 0.0 || player.isPassenger() || !player.onGround()) return;
        try {
            var view = EntityBridge1122.wrap(player);
            if (!(view instanceof legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP)) return;
            var world = legacyconnector.v1_12_2.net.minecraft.entity.Entity.mcc$get$world(view);
            Object provider = world == null ? null : legacyconnector.v1_12_2.net.minecraft.world.World.mcc$get$provider(world);
            if (provider == null || !named(provider.getClass(), MOON)) return;
            Method m = updateFeet;
            if (m == null) {
                Class<?> handler = Class.forName(HANDLER, false, provider.getClass().getClassLoader());
                m = handler.getDeclaredMethod("updateFeet", legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayerMP.class, double.class, double.class);
                m.setAccessible(true);
                updateFeet = m;
            }
            m.invoke(null, view, dx, dz);
        } catch (ClassNotFoundException | NoSuchMethodException | LinkageError e) {
            updateFeetMissing = true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            // the mod's own failure on one step: try again next tick
        }
    }
}
