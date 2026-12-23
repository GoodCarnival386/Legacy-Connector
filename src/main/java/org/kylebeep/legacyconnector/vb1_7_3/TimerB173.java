package org.kylebeep.legacyconnector.vb1_7_3;

import java.lang.reflect.Field;
import legacyconnector.vb1_7_3.net.minecraft.client.Minecraft;
import legacyconnector.vb1_7_3.net.minecraft.client.util.Timer;

/**
 * A mod that replaces the client's private timer changes how fast its game runs. Beta's client ran the single-player world itself, so there
 * everything went faster or slower: the native tick rate, which the server owns and its clients follow. On a server Beta's timer was the
 * client's alone and the world went on at 20 ticks; one player must not change it for everybody, so nothing happens there.
 */
public final class TimerB173 {
    private TimerB173() {}

    /** Called after {@code ModLoader.setPrivateValue} wrote a field. */
    public static void afterWrite(Field field, Object instance, Object value) {
        if (!(instance instanceof Minecraft) || !(value instanceof Timer timer) || !field.getName().equals("timer")) return;
        var server = net.neoforged.neoforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null || !server.isSingleplayer()) return;
        float rate = rate(timer);
        server.execute(() -> {
            var ticks = server.tickRateManager();
            if (ticks.tickrate() != rate) ticks.setTickRate(rate);
        });
    }

    /** The ticks per second asked for, at least the one tick the game's own command allows and at most Beta's ten ticks a frame at 60 frames. */
    static float rate(Timer timer) {
        float rate = timer.tps * timer.tpsScale;
        return Float.isFinite(rate) ? Math.max(1, Math.min(600, rate)) : 20;
    }
}
