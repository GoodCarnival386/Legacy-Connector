package org.kylebeep.legacyconnector.v1_13_2.migrate;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicLong;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * 1.13's {@code ThreadedFileIOBase}: one thread that asks each queued task again and again until it has nothing left to write. The game waited for it
 * when a server stopped, and so does this one.
 */
public final class FileQueue1132 implements Runnable {
    private static final Logger LOG = LogManager.getLogger();
    private static final FileQueue1132 INSTANCE = new FileQueue1132();

    private final List<FileTask1132> tasks = new CopyOnWriteArrayList<>();
    private final AtomicLong queued = new AtomicLong();
    private final AtomicLong saved = new AtomicLong();
    private volatile boolean waiting;
    private boolean started;

    private FileQueue1132() {}

    /** {@code getThreadedIOInstance()}. */
    public static FileQueue1132 func_178779_a() {
        return INSTANCE;
    }

    /** {@code queueIO(task)}: a task that waits already is not queued twice. */
    public synchronized void func_75735_a(FileTask1132 task) {
        if (tasks.contains(task)) return;
        queued.incrementAndGet();
        tasks.add(task);
        if (!started) {
            started = true;
            Thread thread = new Thread(this, "File IO Thread");
            thread.setDaemon(true);
            thread.setPriority(Thread.MIN_PRIORITY);
            thread.start();
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener((net.neoforged.neoforge.event.server.ServerStoppedEvent event) -> {
                try {
                    func_75734_a();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            });
        }
        notifyAll();
    }

    /** {@code waitForFinish()}. */
    public void func_75734_a() throws InterruptedException {
        waiting = true;
        while (queued.get() != saved.get()) Thread.sleep(10L);
        waiting = false;
    }

    @Override
    public void run() {
        try {
            while (true) {
                synchronized (this) {
                    while (tasks.isEmpty()) wait();
                }
                for (FileTask1132 task : tasks) {
                    boolean more = false;
                    try {
                        synchronized (task) {
                            more = task.func_75814_c();
                        }
                    } catch (Throwable t) { // the original's thread ended here and left every later save undone
                        LOG.error("A queued save failed", t);
                    }
                    if (!more) {
                        tasks.remove(task);
                        saved.incrementAndGet();
                    }
                    if (!waiting) Thread.sleep(10L);
                }
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
