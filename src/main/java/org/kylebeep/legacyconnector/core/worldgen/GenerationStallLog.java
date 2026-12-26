package org.kylebeep.legacyconnector.core.worldgen;

import java.lang.management.ManagementFactory;
import java.lang.management.ThreadInfo;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import java.util.function.Supplier;
import net.minecraft.server.MinecraftServer;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Says where chunk generation hangs. A legacy generator that never returns, or two threads that wait for each other, leave a world at "Preparing spawn area"
 * with nothing in the log (#770). While a server runs, a daemon thread looks every few seconds whether a chunk step has ended since; when none has for
 * {@value #LIMIT_SECONDS} s although steps are under way, or the server thread has not ticked for as long, the stacks of the server thread and of every thread
 * that generates go to the log, with the locks they wait for and who holds them. Once per standstill, at most {@value #MAX_REPORTS} times a world.
 *
 * <p>The cost for the game is two counters per chunk step and one write per tick.
 */
public final class GenerationStallLog {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/GenerationStall");
    static final int LIMIT_SECONDS = 60;
    static final int MAX_REPORTS = 3;
    private static final int STACK_DEPTH = 70;

    private static final AtomicLong STARTED = new AtomicLong(), ENDED = new AtomicLong();
    private static volatile long ticks;
    private static volatile Thread watch;

    private GenerationStallLog() {}

    public static void register() {
        NeoForge.EVENT_BUS.addListener((ServerAboutToStartEvent e) -> start(e.getServer()));
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post e) -> ticks++);
        // saving a big world takes its time, and the chunks nobody waits for any more never end
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent e) -> stop());
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent e) -> stop());
    }

    /** A chunk step was started; {@code step} ends with it. */
    public static void step(CompletableFuture<?> step) {
        if (step == null || step.isDone()) {
            ENDED.incrementAndGet();
            STARTED.incrementAndGet();
            return;
        }
        STARTED.incrementAndGet();
        step.whenComplete((done, error) -> ENDED.incrementAndGet());
    }

    /** The step's future; an error it throws is the future's failure, which the game turns into a crash report. Exceptions pass as they do in the game. */
    public static <T> CompletableFuture<T> errorAsResult(Supplier<CompletableFuture<T>> step) {
        try {
            return step.get();
        } catch (Error e) {
            return CompletableFuture.failedFuture(e);
        }
    }

    /** Decides when to report, apart from the clock and the threads. */
    static final class Watch {
        private final long limit;
        private long ended = -1, ticked = -1, stepSince, tickSince;
        private boolean told;
        private int reports;

        Watch(long limit) {
            this.limit = limit;
        }

        /** Why to report now, or null. {@code now} in the unit of the limit; {@code paused}: a singleplayer game that stands still on purpose. */
        String look(long now, long started, long ended, long ticks, boolean paused) {
            boolean stepped = ended != this.ended, ticked = ticks != this.ticked;
            if (stepped || started <= ended) stepSince = now;
            if (ticked || paused) tickSince = now;
            // the server thread may stand still on a slow piece of land that does get on
            if (stepped) tickSince = now;
            if (stepped || ticked && started <= ended) told = false;
            this.ended = ended;
            this.ticked = ticks;
            if (told || reports >= MAX_REPORTS) return null;
            boolean steps = now - stepSince >= limit, server = now - tickSince >= limit;
            if (!steps && !server) return null;
            told = true;
            reports++;
            return steps ? (started - ended) + " chunk step(s) are under way and none has ended" : "the server thread has not finished a tick and no chunk step has ended";
        }
    }

    private static synchronized void start(MinecraftServer server) {
        stop();
        STARTED.set(0);
        ENDED.set(0);
        Thread t = new Thread(() -> run(server::isPaused, why -> LOG.error("{} for {} s: a mod's generator hangs, or threads wait for each other. {}",
                why, LIMIT_SECONDS, dump(server.getRunningThread()))), "LegacyConnector generation watch");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        watch = t;
        t.start();
    }

    private static synchronized void stop() {
        Thread t = watch;
        watch = null;
        if (t != null) t.interrupt();
    }

    private static void run(BooleanSupplier paused, Consumer<String> report) {
        Watch w = new Watch(LIMIT_SECONDS);
        long begun = System.nanoTime();
        while (watch == Thread.currentThread()) {
            try {
                Thread.sleep(5000L);
                long started = STARTED.get(); // before the ended ones: at worst a step too few is under way
                String why = w.look((System.nanoTime() - begun) / 1_000_000_000L, started, ENDED.get(), ticks, paused.getAsBoolean());
                if (why != null) report.accept(why);
            } catch (InterruptedException e) {
                return;
            } catch (RuntimeException | LinkageError e) {
                LOG.debug("Generation watch failed", e); // a diagnostic never takes anything down
            }
        }
    }

    /** The server thread and every thread that has generation or a mod's code on its stack, with their locks; idle workers are only counted. */
    static String dump(Thread server) {
        List<String> shown = new ArrayList<>();
        int idle = 0;
        long serverId = server == null ? -1 : server.threadId();
        for (ThreadInfo info : ManagementFactory.getThreadMXBean().dumpAllThreads(true, true)) {
            if (info == null || info.getThreadId() == Thread.currentThread().threadId()) continue;
            boolean isServer = info.getThreadId() == serverId;
            if (isServer || generates(info.getStackTrace())) shown.add(isServer ? 0 : shown.size(), describe(info));
            else if (info.getThreadName().startsWith("Worker-") || info.getThreadName().startsWith("c2me")) idle++;
        }
        return idle + " worker(s) without work.\n" + String.join("\n", shown);
    }

    static boolean generates(StackTraceElement[] stack) {
        for (StackTraceElement f : stack) {
            String c = f.getClassName();
            if (c.startsWith("net.minecraft.world.level.chunk.") || c.startsWith("net.minecraft.world.level.levelgen.")
                    || c.startsWith("net.minecraft.server.level.") || c.startsWith("legacyconnector.") || c.startsWith("org.kylebeep.legacyconnector.core.worldgen.")) return true;
        }
        return false;
    }

    private static String describe(ThreadInfo info) {
        StringBuilder out = new StringBuilder("    \"").append(info.getThreadName()).append("\" ").append(info.getThreadState());
        if (info.getLockName() != null) {
            out.append(" on ").append(info.getLockName());
            if (info.getLockOwnerName() != null) out.append(", held by \"").append(info.getLockOwnerName()).append('"');
        }
        for (var held : info.getLockedSynchronizers()) out.append("\n        holds ").append(held);
        var monitors = info.getLockedMonitors();
        StackTraceElement[] stack = info.getStackTrace();
        for (int i = 0; i < Math.min(stack.length, STACK_DEPTH); i++) {
            out.append("\n        at ").append(stack[i]);
            for (var m : monitors) if (m.getLockedStackDepth() == i) out.append("\n        holds ").append(m);
        }
        if (stack.length > STACK_DEPTH) out.append("\n        ... ").append(stack.length - STACK_DEPTH).append(" more");
        return out.toString();
    }
}
