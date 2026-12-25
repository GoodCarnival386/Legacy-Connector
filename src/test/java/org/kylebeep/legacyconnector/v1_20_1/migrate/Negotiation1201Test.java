package org.kylebeep.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.authlib.GameProfile;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.FutureTask;
import org.junit.jupiter.api.Test;

class Negotiation1201Test {
    private static final GameProfile WHO = new GameProfile(new UUID(1, 2), "someone");

    @Test
    void theLoginWaitsForTheEnqueuedWork() {
        CompletableFuture<Void> work = new CompletableFuture<>();
        boolean[] done = {false};
        Negotiation1201.ask(null, WHO, e -> {
            assertEquals(WHO, e.getProfile());
            e.enqueueWork(work);
        }, Runnable::run, () -> done[0] = true);
        assertFalse(done[0]);
        work.complete(null);
        assertTrue(done[0]);
    }

    @Test
    void failedWorkAndAFailedListenerLetThePlayerIn() throws Exception {
        CompletableFuture<Void> after = new CompletableFuture<>();
        FutureTask<Void> plain = new FutureTask<>(() -> {
            throw new IllegalStateException("test");
        });
        plain.run();
        Negotiation1201.ask(null, WHO, e -> {
            e.enqueueWork(CompletableFuture.failedFuture(new IllegalStateException("test")));
            e.enqueueWork((java.util.concurrent.Future<Void>) plain);
            throw new IllegalStateException("test");
        }, Runnable::run, () -> after.complete(null));
        after.get(10, java.util.concurrent.TimeUnit.SECONDS);
    }
}
