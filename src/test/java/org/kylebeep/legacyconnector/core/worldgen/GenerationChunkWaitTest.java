package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;
import net.minecraft.server.level.ChunkResult;
import org.junit.jupiter.api.Test;

class GenerationChunkWaitTest {
    @Test
    void aChunkThatNeverArrivesStopsTheGenerator() {
        var never = new CompletableFuture<ChunkResult<String>>();
        var error = assertTimeoutPreemptively(Duration.ofSeconds(10),
                () -> assertThrows(IllegalStateException.class, () -> GenerationChunkWait.await(never, 3, -4, true, 50)));
        assertTrue(error.getMessage().contains("[3, -4]"), error.getMessage());
        assertTrue(GenerationChunkWait.inVain);
        org.kylebeep.legacyconnector.core.WorldStateReset.serverStopped();
        org.junit.jupiter.api.Assertions.assertFalse(GenerationChunkWait.inVain, "the next world waits the full time again");
    }

    @Test
    void aChunkOnItsWayIsWaitedFor() {
        var soon = new CompletableFuture<ChunkResult<String>>().completeOnTimeout(ChunkResult.of("chunk"), 100, TimeUnit.MILLISECONDS);
        assertEquals("chunk", GenerationChunkWait.await(soon, 0, 0, true, 10_000));
    }

    @Test
    void aMissingChunkIsAnErrorOnlyWhenItWasToBeLoaded() {
        CompletableFuture<ChunkResult<String>> none = CompletableFuture.completedFuture(ChunkResult.error("unloaded"));
        assertNull(GenerationChunkWait.await(none, 0, 0, false, 1000));
        assertThrows(IllegalStateException.class, () -> GenerationChunkWait.await(none, 0, 0, true, 1000));
    }

    @Test
    void anErrorOfTheChunkIsPassedOn() {
        var broken = CompletableFuture.<ChunkResult<String>>failedFuture(new ArithmeticException("x"));
        assertTrue(assertThrows(CompletionException.class, () -> GenerationChunkWait.await(broken, 0, 0, true, 1000)).getCause() instanceof ArithmeticException);
    }
}
