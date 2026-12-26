package org.kylebeep.legacyconnector.core.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;
import org.junit.jupiter.api.Test;

/** A legacy generator step that throws still completes, so the chunk finishes instead of freezing the server; anything else stays as it was. */
class LegacyGeneratorStepsTest {
    private static final Object GENERATOR = new Object();
    private static final Object CHUNK = new Object();
    private static final Function<Throwable, String> LEGACY = e -> "oldmod";
    private static final Function<Throwable, String> NOT_LEGACY = e -> null;

    @Test
    void aThrowingLegacyStepStillCompletesTheFuture() throws Exception {
        CompletableFuture<Object> thrown = LegacyGeneratorSteps.future(GENERATOR, "fillFromNoise", CHUNK, () -> {
            throw new IllegalStateException("broken generator");
        }, LEGACY);
        assertSame(CHUNK, thrown.get(1, TimeUnit.SECONDS));

        // a step that fails later, on a worker thread
        CompletableFuture<Object> later = new CompletableFuture<>();
        CompletableFuture<Object> guarded = LegacyGeneratorSteps.future(GENERATOR, "createBiomes", CHUNK, () -> later, LEGACY);
        later.completeExceptionally(new AbstractMethodError("spawnOriginalMobs"));
        assertSame(CHUNK, guarded.get(1, TimeUnit.SECONDS));

        // a step that works answers its own result
        Object other = new Object();
        assertSame(other, LegacyGeneratorSteps.future(GENERATOR, "fillFromNoise", CHUNK, () -> CompletableFuture.completedFuture(other), LEGACY)
                .get(1, TimeUnit.SECONDS));

        // a step in place
        LegacyGeneratorSteps.run(GENERATOR, "buildSurface", () -> {
            throw new NoSuchMethodError("old surface");
        }, LEGACY);
    }

    /** A lambda built for another signature throws with no frame of the mod: the class the message names still says whose it is. */
    @Test
    void theModOfAnErrorWithoutItsCodeIsReadFromTheMessage() {
        Error lambda = new AbstractMethodError("Receiver class net.example.entity.Raccoon$$Lambda/0x0001 does not define or inherit an "
                + "implementation of the resolved method 'abstract boolean test(net.minecraft.world.entity.EntityType)'");
        Function<String, String> modules = name -> name.equals("net.example.entity.Raccoon") ? "oldmod" : "minecraft";
        assertEquals("oldmod", LegacyGeneratorSteps.namedInMessage(lambda, modules, "oldmod"::equals));
        assertEquals("oldmod", LegacyGeneratorSteps.namedInMessage(new RuntimeException(lambda), modules, "oldmod"::equals));
        assertEquals(null, LegacyGeneratorSteps.namedInMessage(new IllegalStateException("no class here"), modules, "oldmod"::equals));
    }

    @Test
    void aRunawayRecursionStillCompletesTheStep() throws Exception {
        LegacyGeneratorSteps.run(GENERATOR, "spawnOriginalMobs", () -> {
            throw new StackOverflowError();
        }, LEGACY);
        assertThrows(OutOfMemoryError.class, () -> LegacyGeneratorSteps.run(GENERATOR, "spawnOriginalMobs", () -> {
            throw new OutOfMemoryError("test");
        }, LEGACY));
    }

    @Test
    void anythingElseStaysAsTheGameHasIt() {
        assertThrows(IllegalStateException.class, () -> LegacyGeneratorSteps.run(GENERATOR, "buildSurface", () -> {
            throw new IllegalStateException("vanilla");
        }, NOT_LEGACY));
        assertThrows(IllegalStateException.class, () -> LegacyGeneratorSteps.future(GENERATOR, "fillFromNoise", CHUNK, () -> {
            throw new IllegalStateException("vanilla");
        }, NOT_LEGACY));
        CompletableFuture<Object> later = new CompletableFuture<>();
        CompletableFuture<Object> passed = LegacyGeneratorSteps.future(GENERATOR, "fillFromNoise", CHUNK, () -> later, NOT_LEGACY);
        later.completeExceptionally(new IllegalStateException("vanilla"));
        ExecutionException e = assertThrows(ExecutionException.class, () -> passed.get(1, TimeUnit.SECONDS));
        assertTrue(e.getCause() instanceof IllegalStateException);
        assertEquals("vanilla", e.getCause().getMessage());
    }

    @org.junit.jupiter.api.Test
    void anUnnamedFailureIsPassedOverOnlyWhereTheTerrainIsWhole() {
        String unnamed = LegacyGeneratorSteps.UNNAMED;
        org.junit.jupiter.api.Assertions.assertEquals(unnamed, LegacyGeneratorSteps.contained("spawnOriginalMobs", unnamed));
        org.junit.jupiter.api.Assertions.assertEquals(unnamed, LegacyGeneratorSteps.contained("applyBiomeDecoration", unnamed));
        org.junit.jupiter.api.Assertions.assertNull(LegacyGeneratorSteps.contained("fillFromNoise", unnamed));
        org.junit.jupiter.api.Assertions.assertEquals("somemod", LegacyGeneratorSteps.contained("fillFromNoise", "somemod"));
        org.junit.jupiter.api.Assertions.assertNull(LegacyGeneratorSteps.contained("spawnOriginalMobs", null));
    }
}
