package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.authlib.GameProfile;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Future;
import java.util.concurrent.FutureTask;
import java.util.function.Consumer;
import legacyconnector.v1_20_1.net.minecraftforge.event.entity.player.PlayerNegotiationEvent;
import org.junit.jupiter.api.Test;

class Negotiation1201Test {
    private static final GameProfile WHO = new GameProfile(new UUID(1, 2), "someone");
    private final List<String> got = new ArrayList<>();
    private boolean connected = true;
    private final Negotiation1201.Login login = new Negotiation1201.Login(() -> got.add("in"), why -> got.add(why.toString()), () -> connected);

    private boolean ask(boolean ownWorld, Consumer<PlayerNegotiationEvent> handler) {
        return Negotiation1201.ask(null, WHO, ownWorld, handler, Runnable::run, login);
    }

    @Test
    void theLoginWaitsForTheEnqueuedWork() {
        CompletableFuture<Void> work = new CompletableFuture<>();
        assertTrue(ask(false, e -> {
            assertEquals(WHO, e.getProfile());
            e.enqueueWork(work);
        }));
        assertTrue(login.tick());
        assertEquals(List.of(), got);
        work.complete(null);
        assertEquals(List.of("in"), got);
        assertFalse(login.tick());
    }

    @Test
    void withoutWorkNobodyWaits() {
        assertFalse(ask(false, e -> { }));
        assertEquals(List.of("in"), got);
    }

    @Test
    void failedWorkLetsThePlayerIn() throws Exception {
        CompletableFuture<Void> in = new CompletableFuture<>();
        FutureTask<Void> plain = new FutureTask<>(() -> {
            throw new IllegalStateException("test");
        });
        plain.run();
        Negotiation1201.ask(null, WHO, false, e -> {
            e.enqueueWork(CompletableFuture.failedFuture(new IllegalStateException("test")));
            e.enqueueWork((Future<Void>) plain);
        }, Runnable::run, new Negotiation1201.Login(() -> in.complete(null), why -> in.completeExceptionally(new AssertionError(why)), () -> true));
        in.get(10, java.util.concurrent.TimeUnit.SECONDS);
    }

    /** The game's own limit for a login, which work that never ends ran into as well. */
    @Test
    void workThatNeverEndsEndsTheLoginAtTheSixHundredthTick() {
        CompletableFuture<Void> work = new CompletableFuture<>();
        assertTrue(ask(false, e -> e.enqueueWork(work)));
        for (int i = 1; i < 600; i++) assertTrue(login.tick(), "tick " + i);
        assertEquals(List.of(), got);
        assertFalse(login.tick());
        assertEquals(1, got.size());
        assertTrue(got.get(0).contains("multiplayer.disconnect.slow_login"), got.get(0));
        work.complete(null);
        assertEquals(1, got.size(), "the player is gone: the login does not go on");
    }

    @Test
    void aPlayerWhoLeftIsNoLongerWaitedFor() {
        assertTrue(ask(false, e -> e.enqueueWork(new CompletableFuture<>())));
        connected = false;
        assertFalse(login.tick());
        assertEquals(List.of(), got);
    }

    @Test
    void aFailedHandlerEndsTheConnectionButNotAWorldOfOnesOwn() {
        Consumer<PlayerNegotiationEvent> broken = e -> {
            throw new IllegalStateException("test");
        };
        assertFalse(ask(false, broken));
        assertEquals(1, got.size());
        assertTrue(got.get(0).contains("Internal server error"), got.get(0));
        List<String> own = new ArrayList<>();
        Negotiation1201.ask(null, WHO, true, broken, Runnable::run, new Negotiation1201.Login(() -> own.add("in"), why -> own.add("refused"), () -> true));
        assertEquals(List.of("in"), own);
    }
}
