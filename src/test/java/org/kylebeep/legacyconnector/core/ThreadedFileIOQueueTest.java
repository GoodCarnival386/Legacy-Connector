package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CyclicBarrier;
import org.junit.jupiter.api.Test;

/** Writers queued from several threads at once are each counted; {@code waitForFinish} waits for that count. */
class ThreadedFileIOQueueTest {
    private static final int THREADS = 8, EACH = 2000;

    private static void queued(Object io, Runnable queueOne) throws Exception {
        var count = io.getClass().getDeclaredField("writeQueuedCounter");
        count.setAccessible(true);
        long before = count.getLong(io);
        var start = new CyclicBarrier(THREADS);
        List<Thread> threads = new ArrayList<>();
        for (int t = 0; t < THREADS; t++) {
            Thread one = new Thread(() -> {
                try {
                    start.await();
                } catch (Exception e) {
                    throw new IllegalStateException(e);
                }
                for (int i = 0; i < EACH; i++) queueOne.run();
            });
            one.setDaemon(true);
            one.start();
            threads.add(one);
        }
        for (Thread one : threads) one.join();
        assertEquals(THREADS * EACH, count.getLong(io) - before, "writers counted");
    }

    @Test
    void of1710() throws Exception {
        var io = legacyconnector.v1_7_10.net.minecraft.world.storage.ThreadedFileIOBase.threadedIOInstance;
        queued(io, () -> io.queueIO(new legacyconnector.v1_7_10.net.minecraft.world.storage.IThreadedFileIO() {
            @Override
            public boolean writeNextIO() {
                return false;
            }
        }));
    }

    @Test
    void of1122() throws Exception {
        var io = legacyconnector.v1_12_2.net.minecraft.world.storage.ThreadedFileIOBase.getThreadedIOInstance();
        queued(io, () -> io.queueIO(new legacyconnector.v1_12_2.net.minecraft.world.storage.IThreadedFileIO() {
            @Override
            public boolean writeNextIO() {
                return false;
            }
        }));
    }
}
