package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.Allocated;

/** The central reset hook: every registered action runs on a stop or logout, and one failing action does not stop the others. */
class WorldStateResetTest {
    @Test
    void theLegacyStopWaitMarkerDoesNotOwnTheServer() throws Exception {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        var handler = legacyconnector.v1_12_2.net.minecraftforge.fml.common.FMLCommonHandler.instance();
        var marker = handler.getClass().getDeclaredField("mcc$stopping");
        marker.setAccessible(true);
        var lifecycle = net.neoforged.neoforge.server.ServerLifecycleHooks.class.getDeclaredField("currentServer");
        lifecycle.setAccessible(true);
        var previous = lifecycle.get(null);
        var server = Allocated.of(net.minecraft.server.dedicated.DedicatedServer.class);
        try {
            lifecycle.set(null, server);
            handler.expectServerStopped();
            assertSame(server, ((java.lang.ref.WeakReference<?>) marker.get(handler)).get());
        } finally {
            lifecycle.set(null, previous);
            handler.expectServerStopped();
        }
    }

    @Test
    void serverStopRunsServerAndBothKindsOnly() {
        AtomicInteger server = new AtomicInteger();
        AtomicInteger client = new AtomicInteger();
        AtomicInteger both = new AtomicInteger();
        WorldStateReset.onServerStopped(server::incrementAndGet);
        WorldStateReset.onClientLogout(client::incrementAndGet);
        WorldStateReset.onWorldLeft(both::incrementAndGet);
        WorldStateReset.serverStopped();
        assertEquals(1, server.get());
        assertEquals(0, client.get());
        assertEquals(1, both.get());
        WorldStateReset.clientLoggedOut();
        assertEquals(1, server.get());
        assertEquals(1, client.get());
        assertEquals(2, both.get());
    }

    @Test
    void aFailingActionDoesNotSkipTheRest() {
        AtomicInteger after = new AtomicInteger();
        WorldStateReset.onServerStopped(() -> {
            throw new IllegalStateException("boom");
        });
        WorldStateReset.onServerStopped(after::incrementAndGet);
        WorldStateReset.serverStopped();
        assertEquals(1, after.get());
    }
}
