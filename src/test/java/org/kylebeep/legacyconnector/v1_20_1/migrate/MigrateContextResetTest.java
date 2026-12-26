package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.registries.VanillaRegistries;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.core.WorldStateReset;

/** The registry access a bridge call remembered belongs to one world: after the world is left it must not be handed out again (#113's class). */
class MigrateContextResetTest {
    @BeforeAll
    static void bootstrapMinecraft() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(
                java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    @Test
    void rememberedProviderIsForgottenWhenTheWorldIsLeft() {
        HolderLookup.Provider first = VanillaRegistries.createLookup();
        MigrateContext.remember(first);
        assertSame(first, MigrateContext.provider());
        WorldStateReset.serverStopped();
        assertNotSame(first, MigrateContext.provider());

        HolderLookup.Provider second = VanillaRegistries.createLookup();
        MigrateContext.remember(second);
        assertSame(second, MigrateContext.provider());
        WorldStateReset.clientLoggedOut();
        assertNotSame(second, MigrateContext.provider());
    }

    /** A world's access: it has the data-driven registries (dimension types) every world has. */
    private static net.minecraft.core.RegistryAccess worldAccess() {
        var dimensions = new net.minecraft.core.MappedRegistry<>(net.minecraft.core.registries.Registries.DIMENSION_TYPE, com.mojang.serialization.Lifecycle.stable());
        dimensions.freeze();
        return new net.minecraft.core.RegistryAccess.ImmutableRegistryAccess(java.util.List.of(dimensions)).freeze();
    }

    @Test
    void worldlessAccessNeverHidesTheWorldsRegistries() {
        var world = worldAccess();
        MigrateContext.remember(world);
        assertSame(world, MigrateContext.registries());
        // translated code hands the layer's own built-in-only fallback back to a bridged method: it must not replace the world's access
        MigrateContext.remember(net.minecraft.core.RegistryAccess.fromRegistryOfRegistries(net.minecraft.core.registries.BuiltInRegistries.REGISTRY));
        assertSame(world, MigrateContext.registries());
        WorldStateReset.clientLoggedOut();
        // no world: the fallback, which is world-less, and remembering it changes nothing
        var none = MigrateContext.registries();
        org.junit.jupiter.api.Assertions.assertTrue(MigrateContext.worldless(none));
        MigrateContext.remember(none);
        var next = worldAccess();
        MigrateContext.remember(next);
        assertSame(next, MigrateContext.registries());
        WorldStateReset.clientLoggedOut();
    }

    @Test
    void anotherThreadsRememberedProviderIsInvalidatedToo() throws Exception {
        HolderLookup.Provider p = VanillaRegistries.createLookup();
        var seen = new HolderLookup.Provider[2];
        var remembered = new java.util.concurrent.CountDownLatch(1);
        var reset = new java.util.concurrent.CountDownLatch(1);
        Thread t = new Thread(() -> {
            MigrateContext.remember(p);
            seen[0] = MigrateContext.provider();
            remembered.countDown();
            try {
                reset.await();
            } catch (InterruptedException e) {
                return;
            }
            seen[1] = MigrateContext.provider();
        });
        t.start();
        remembered.await();
        WorldStateReset.serverStopped();
        reset.countDown();
        t.join();
        assertSame(p, seen[0]);
        assertNotSame(p, seen[1]);
    }

    /** An idle worker thread must not keep the world it last worked for (#744): forgetting the value is not enough, it has to be free. */
    @Test
    void anIdleThreadDoesNotKeepTheLeftWorld() throws Exception {
        var remembered = new java.util.concurrent.CountDownLatch(1);
        var end = new java.util.concurrent.CountDownLatch(1);
        var kept = new java.lang.ref.WeakReference<?>[1];
        Thread idle = new Thread(() -> {
            kept[0] = rememberNewWorld();
            remembered.countDown();
            try {
                end.await();
            } catch (InterruptedException e) {
                // the test is over
            }
        });
        idle.start();
        try {
            remembered.await();
            WorldStateReset.serverStopped();
            for (int i = 0; i < 50 && kept[0].get() != null; i++) {
                System.gc();
                Thread.sleep(20);
            }
            org.junit.jupiter.api.Assertions.assertTrue(idle.isAlive());
            org.junit.jupiter.api.Assertions.assertNull(kept[0].get());
        } finally {
            end.countDown();
            idle.join();
        }
    }

    private static java.lang.ref.WeakReference<?> rememberNewWorld() {
        var world = worldAccess();
        MigrateContext.remember(world);
        return new java.lang.ref.WeakReference<>(world);
    }
}
