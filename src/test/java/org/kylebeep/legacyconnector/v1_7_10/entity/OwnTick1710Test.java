package org.kylebeep.legacyconnector.v1_7_10.entity;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Modifier;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.monster.EntityMob;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.kylebeep.legacyconnector.BlocksLevel;

/** The client's and the server's mobs tick at the same time in single player: neither side's tick marks, or keeps, the other side's mob. */
@org.junit.jupiter.api.extension.ExtendWith(org.kylebeep.legacyconnector.NumberTablesReset.class)
class OwnTick1710Test {
    /** A mob whose update does what the test says. */
    public static class Told extends EntityMob {
        Runnable update = () -> {};

        public Told(World world) {
            super(world);
        }

        @Override
        public void onUpdate() {
            update.run();
        }
    }

    @BeforeAll
    static void boot() {
        org.kylebeep.legacyconnector.GameForTests.living();
    }

    private static Told mob() throws ReflectiveOperationException {
        return HostedMob1710.in(Told.class, BlocksLevel.of(Map.of()));
    }

    private static void await(CountDownLatch latch) {
        try {
            assertTrue(latch.await(20, TimeUnit.SECONDS), "the other side came");
        } catch (InterruptedException e) {
            throw new AssertionError(e);
        }
    }

    /** The server's mob starts, the client's starts, the server's ends, the client's ends: the order that left the server's mob behind. */
    @Test
    @Timeout(60)
    void twoSidesAtOnce() throws Exception {
        Told server = mob(), client = mob();
        var serverHost = HostedMob1710.host(server);
        var clientHost = HostedMob1710.host(client);
        var serverIn = new CountDownLatch(1);
        var clientIn = new CountDownLatch(1);
        var serverOut = new CountDownLatch(1);
        boolean[] own = new boolean[2];
        server.update = () -> {
            serverIn.countDown();
            await(clientIn);
            own[0] = LegacyMobHost.mcc$inOwnTick(serverHost);
            assertFalse(LegacyMobHost.mcc$inOwnTick(clientHost), "the client tick belongs to a different thread");
        };
        client.update = () -> {
            clientIn.countDown();
            await(serverOut);
            own[1] = LegacyMobHost.mcc$inOwnTick(clientHost);
        };
        var serverSide = CompletableFuture.runAsync(() -> {
            try {
                serverHost.tick();
                assertFalse(LegacyMobHost.mcc$inOwnTick(serverHost), "the server thread clears its own tick");
            } finally {
                serverOut.countDown();
            }
        });
        await(serverIn);
        clientHost.tick();
        serverSide.get(20, TimeUnit.SECONDS);
        assertTrue(own[0], "the server's mob, while the client's ticks too");
        assertTrue(own[1], "the client's mob, after the server's has ended");
        assertFalse(LegacyMobHost.mcc$inOwnTick(serverHost), "nothing is left of the server's tick");
        assertFalse(LegacyMobHost.mcc$inOwnTick(clientHost), "nothing is left of the client's tick");
    }

    @Test
    void aNestedTickCanPushTheOuterMob() throws Exception {
        Told outer = mob(), inner = mob();
        var outerHost = HostedMob1710.host(outer);
        var innerHost = HostedMob1710.host(inner);
        inner.update = () -> {
            Entity.mcc$set$motionX(inner, 0.25);
            assertFalse(innerHost.hurtMarked, "the inner mob's own motion does not need a packet");
            Entity.mcc$set$motionX(outer, 0.5);
            assertTrue(outerHost.hurtMarked, "a push by a different ticking mob must be synced");
        };
        outer.update = () -> {
            Entity.mcc$set$motionX(outer, 0.25);
            assertFalse(outerHost.hurtMarked);
            innerHost.tick();
            outerHost.hurtMarked = false;
            Entity.mcc$set$motionX(outer, 0.75);
            assertFalse(outerHost.hurtMarked, "the outer mob resumes its own tick");
        };
        outerHost.tick();
        Entity.mcc$set$motionX(outer, 1.0);
        assertTrue(outerHost.hurtMarked, "outside the tick, the push must be synced");
    }

    @Test
    void tickScopeIsClearedWhenTheCallbackThrows() throws Exception {
        Told mob = mob();
        var host = HostedMob1710.host(mob);
        mob.update = () -> { throw new IllegalStateException("test tick failure"); };
        host.tick();
        assertFalse(LegacyMobHost.mcc$inOwnTick(host));
        Entity.mcc$set$motionX(mob, 0.5);
        assertTrue(host.hurtMarked);
    }

    @Test
    void theHostClassKeepsNoEntity() {
        var kept = Arrays.stream(LegacyMobHost.class.getDeclaredFields()).filter(f -> Modifier.isStatic(f.getModifiers()))
                .filter(f -> net.minecraft.world.entity.Entity.class.isAssignableFrom(f.getType())).map(java.lang.reflect.Field::getName).toList();
        assertEquals(List.of(), kept, "a static entity holds its whole world after the player has left it");
    }
}
