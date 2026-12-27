package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import legacyconnector.v1_20_1.net.minecraftforge.fml.ModLoadingStage;
import org.junit.jupiter.api.Test;

/** #742: a mod's constructor enqueues on the CONSTRUCT stage's queue and another mod needs that work to have run before registration. */
class StageQueue1201Test {
    @Test
    void workWaitsForTheStagesEventAndRunsThereInOrder() {
        List<String> ran = new ArrayList<>();
        var queue = ModLoadingStage.CONSTRUCT.getDeferredWorkQueue();
        CompletableFuture<Void> first = queue.enqueueWork(null, () -> {
            ran.add("first");
        });
        queue.enqueueWork(null, () -> {
            ran.add("second");
        });
        assertTrue(ran.isEmpty(), ran.toString());
        ModLoadingStage.CONSTRUCT.mcc$run();
        assertEquals(List.of("first", "second"), ran);
        assertTrue(first.isDone());
        queue.enqueueWork(null, () -> {
            ran.add("late");
        });
        assertEquals("late", ran.get(2), "the stage is over: at once");
    }
}
