package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Blocks that watch each other and answer every change with one end at the server's limit, without a deep stack. */
class ObservedChanges1122Test {
    private int told;

    private void echo(int limit) {
        told++;
        ObservedChanges1122.tell(() -> limit, () -> echo(limit));
    }

    @Test
    void aLoopEndsAtTheLimitAndTheNextChangeIsTold() {
        ObservedChanges1122.tell(() -> 100_000, () -> echo(100_000));
        assertEquals(100_000, told);
        told = 0;
        ObservedChanges1122.tell(() -> 5, () -> echo(5));
        assertEquals(5, told);
    }

    @Test
    void aChangeInsideOneWaitsForItsEnd() {
        List<String> order = new ArrayList<>();
        ObservedChanges1122.tell(() -> 10, () -> {
            ObservedChanges1122.tell(() -> 10, () -> order.add("inner"));
            order.add("outer");
        });
        assertEquals(List.of("outer", "inner"), order);
    }

    @Test
    void anErrorEndsTheChain() {
        List<String> order = new ArrayList<>();
        assertThrows(IllegalStateException.class, () -> ObservedChanges1122.tell(() -> 10, () -> {
            ObservedChanges1122.tell(() -> 10, () -> order.add("lost"));
            throw new IllegalStateException();
        }));
        ObservedChanges1122.tell(() -> 10, () -> order.add("next"));
        assertEquals(List.of("next"), order);
    }
}
