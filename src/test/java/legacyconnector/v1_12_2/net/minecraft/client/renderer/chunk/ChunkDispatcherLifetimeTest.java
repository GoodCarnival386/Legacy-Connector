package legacyconnector.v1_12_2.net.minecraft.client.renderer.chunk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;

class ChunkDispatcherLifetimeTest {
    @Test
    void discardsBothQueuesAndRunsTheirFinishCallbacks() {
        var dispatcher = new ChunkRenderDispatcher();
        var primary = dispatcher.mcc$queue();
        var alternate = new LinkedBlockingQueue<ChunkCompileTaskGenerator>();
        dispatcher.mcc$setQueue(alternate);
        var finished = new AtomicInteger();
        for (var queue : java.util.List.of(primary, alternate)) {
            var task = new ChunkCompileTaskGenerator(null, ChunkCompileTaskGenerator.Type.RESORT_TRANSPARENCY, 0);
            task.addFinishRunnable(finished::incrementAndGet);
            queue.add(task);
        }

        dispatcher.mcc$discardWorldWork();

        assertTrue(primary.isEmpty());
        assertTrue(alternate.isEmpty());
        assertSame(alternate, dispatcher.mcc$queue());
        assertEquals(2, finished.get());
    }
}