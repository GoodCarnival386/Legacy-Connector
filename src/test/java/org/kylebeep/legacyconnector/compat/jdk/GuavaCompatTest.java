package org.kylebeep.legacyconnector.compat.jdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.SettableFuture;
import org.junit.jupiter.api.Test;

class GuavaCompatTest {
    /** Guava 21's {@code whenAllComplete(...).call(callable)} (XaeroPlus): the callable runs where the last future was completed. */
    @Test
    void aCombinerCallsWithoutAnExecutor() throws Exception {
        SettableFuture<String> one = SettableFuture.create(), two = SettableFuture.create();
        var both = GuavaCompat.call(Futures.whenAllComplete(one, two), () -> one.get() + two.get() + Thread.currentThread().getName());
        var later = GuavaCompat.callAsync(Futures.whenAllComplete(one), () -> two);
        one.set("a");
        assertFalse(both.isDone());
        two.set("b");
        assertEquals("ab" + Thread.currentThread().getName(), both.get());
        assertEquals("b", later.get());
    }
}
