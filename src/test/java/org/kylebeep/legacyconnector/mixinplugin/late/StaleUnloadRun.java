package org.kylebeep.legacyconnector.mixinplugin.late;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.List;
import java.util.Map;
import java.util.Queue;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.dedicated.DedicatedServer;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ChunkMap;
import net.minecraft.server.level.GenerationChunkHolder;
import net.minecraft.server.level.ServerLevel;

/**
 * One unload order in the {@link ChunkMap} the class path gives, in a JVM of its own. Prints for each case how often the queue was asked for more time and what
 * is left in it. Vanilla asks for ever, so the time runs out after {@value #ROUNDS} questions.
 */
public final class StaleUnloadRun {
    static final int ROUNDS = 5000;
    private static final long POS = 42;

    private static ChunkHolder held;

    private StaleUnloadRun() {}

    public static void main(String[] args) throws Exception {
        Field dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        java.io.PrintStream out = new java.io.PrintStream(new java.io.FileOutputStream(args[0]), true);
        out.println("stale stopping " + run(true, false, 1));
        out.println("stale running " + run(false, false, 1));
        out.println("pending stopping " + run(true, true, 1));
        out.println("stale flush " + flush());
        out.println("stale slice " + slice());
        out.println("stale settling " + settling());
        out.println("sequences " + StaleUnloadSequences.run(Integer.parseInt(args[1]), Boolean.parseBoolean(args[2])));
        System.exit(0);
    }

    /** {@code /save-all flush} on a running server, then the same order in the next tick: only the flush drops it. */
    private static String flush() throws Exception {
        ChunkMap map = map(false, false, 1);
        Queue<?> queue = (Queue<?>) get(map, "unloadQueue");
        Method save = ChunkMap.class.getDeclaredMethod("saveAllChunks", boolean.class);
        save.setAccessible(true);
        Object[] failure = {null};
        Thread t = new Thread(() -> {
            try {
                save.invoke(map, true);
            } catch (java.lang.reflect.InvocationTargetException e) {
                failure[0] = e.getCause(); // the storage worker this map does not have, asked for after the queue
            } catch (ReflectiveOperationException e) {
                failure[0] = e;
            }
        });
        t.setDaemon(true);
        t.start();
        t.join(5000);
        if (t.isAlive()) return "hangs";
        boolean worker = failure[0] instanceof NullPointerException && java.util.Arrays.stream(((Throwable) failure[0]).getStackTrace()).anyMatch(f -> f.getMethodName().equals("flushWorker"));
        String after = "ended at the worker " + worker + " left " + queue.size();
        order(map, held);
        return after + ", next order queued " + queue.size();
    }

    /** What {@code LevelUnloads} gives a level it unloads on a running server: the round ends, so its next step, the chunk tasks, gets its turn. */
    private static String slice() throws Exception {
        ChunkMap map = map(false, false, 1);
        Method process = ChunkMap.class.getDeclaredMethod("processUnloads", BooleanSupplier.class);
        process.setAccessible(true);
        Thread t = new Thread(() -> {
            try {
                process.invoke(map, org.kylebeep.legacyconnector.core.LevelUnloads.slice());
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        });
        t.setDaemon(true);
        t.start();
        t.join(10000);
        return (t.isAlive() ? "hangs" : "ended") + " left " + ((Queue<?>) get(map, "unloadQueue")).size();
    }

    /** The level is being unloaded and the round has no end, which is what C2ME makes of it (2147483647 for the size of the queue). */
    private static String settling() throws Exception {
        ChunkMap map = map(false, false, 1);
        set(org.kylebeep.legacyconnector.core.LevelUnloads.class, null, "settling", get(map, "level"));
        try {
            return ticked(map);
        } finally {
            set(org.kylebeep.legacyconnector.core.LevelUnloads.class, null, "settling", null);
        }
    }

    /** @param pending whether the chunk is still to be unloaded @param claims how many generation tasks hold the chunk */
    private static String run(boolean stopping, boolean pending, int claims) throws Exception {
        return ticked(map(stopping, pending, claims));
    }

    private static String ticked(ChunkMap map) throws Exception {
        Queue<?> queue = (Queue<?>) get(map, "unloadQueue");
        int queued = queue.size();
        int[] asked = {0};
        BooleanSupplier time = () -> ++asked[0] <= ROUNDS;
        Method process = ChunkMap.class.getDeclaredMethod("processUnloads", BooleanSupplier.class);
        process.setAccessible(true);
        process.invoke(map, time);
        return "queued " + queued + " ended " + (asked[0] <= ROUNDS) + " left " + queue.size();
    }

    static ChunkMap map(boolean stopping, boolean pending, int claims) throws Exception {
        DedicatedServer server = make(DedicatedServer.class);
        set(MinecraftServer.class, server, "stopped", stopping);
        ServerLevel level = make(ServerLevel.class);
        set(ServerLevel.class, level, "server", server);
        ChunkHolder holder = held = make(ChunkHolder.class);
        set(GenerationChunkHolder.class, holder, "generationRefCount", new AtomicInteger(claims));
        set(ChunkHolder.class, holder, "saveSync", CompletableFuture.completedFuture(null));
        Long2ObjectLinkedOpenHashMap<ChunkHolder> unloads = new Long2ObjectLinkedOpenHashMap<>();
        Queue<Runnable> queue = new ConcurrentLinkedQueue<>();
        ChunkMap map = make(ChunkMap.class);
        set(ChunkMap.class, map, "level", level);
        set(ChunkMap.class, map, "pendingUnloads", unloads);
        set(ChunkMap.class, map, "unloadQueue", queue);
        set(ChunkMap.class, map, "toDrop", new LongOpenHashSet());
        set(ChunkMap.class, map, "updatingChunkMap", new Long2ObjectLinkedOpenHashMap<ChunkHolder>());
        set(ChunkMap.class, map, "visibleChunkMap", new Long2ObjectLinkedOpenHashMap<ChunkHolder>());
        // the order as processUnloads makes it, then the chunk is wanted again
        unloads.put(POS, holder);
        order(map, holder);
        if (!pending) unloads.remove(POS);
        return map;
    }

    private static void order(ChunkMap map, ChunkHolder holder) throws Exception {
        Method schedule = ChunkMap.class.getDeclaredMethod("scheduleUnload", long.class, ChunkHolder.class);
        schedule.setAccessible(true);
        schedule.invoke(map, POS, holder);
    }

    static Object get(ChunkMap map, String name) throws Exception {
        Field f = ChunkMap.class.getDeclaredField(name);
        f.setAccessible(true);
        return f.get(map);
    }

    static <T> T make(Class<T> type) throws Exception {
        Field f = sun.misc.Unsafe.class.getDeclaredField("theUnsafe");
        f.setAccessible(true);
        return type.cast(((sun.misc.Unsafe) f.get(null)).allocateInstance(type));
    }

    static void set(Class<?> owner, Object on, String name, Object value) throws Exception {
        Field f = owner.getDeclaredField(name);
        f.setAccessible(true);
        f.set(on, value);
    }
}
