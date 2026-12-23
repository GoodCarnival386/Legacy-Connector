package org.kylebeep.legacyconnector.core;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.kylebeep.legacyconnector.core.flags.Flags;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Says in the log what a server that falls behind is busy with, and when it catches up. The game only prints how far behind it is. Two lines:
 * <ul>
 *   <li>behind by more than {@code legacyconnector.serverLagMs} (default three seconds, 0 turns both off): five seconds of samples of the server
 *       thread as a tree of its busiest methods, at most once a minute;</li>
 *   <li>100 ticks run in less than half their time: a server that was behind runs its missed ticks without a pause as soon as they are cheap, so
 *       everything counted in ticks (an effect, a mod's five second ability) is over in a moment for the player.</li>
 * </ul>
 * A normal tick costs two array writes and a volatile write; nothing is sampled while the server keeps up.
 */
public final class ServerLagLog {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Stall");
    private static final int MAX_REPORTS = 8, SAMPLES = 200, SAMPLE_MS = 25;
    /** Joining a world makes every server fall behind for a moment. */
    private static final int START_TICKS = 200;

    private static volatile Thread serverThread;
    private static volatile long behind;
    private static final Pace PACE = new Pace();

    private ServerLagLog() {}

    public static void register(IEventBus game) {
        int limit = Flags.SERVER_LAG_MS.getInt(3000);
        if (limit <= 0) return;
        game.addListener((ServerTickEvent.Pre e) -> tick(e.getServer()));
        game.addListener((ServerStoppedEvent e) -> {
            serverThread = null;
            behind = 0;
            PACE.reset();
        });
        Thread watcher = new Thread(() -> watch(limit * 1_000_000L), "LegacyConnector server lag watch");
        watcher.setDaemon(true);
        watcher.setPriority(Thread.MIN_PRIORITY);
        watcher.start();
    }

    private static void tick(MinecraftServer server) {
        var rate = server.tickRateManager();
        if (rate.isSprinting() || server.getTickCount() < START_TICKS) {
            behind = 0;
            PACE.reset();
            return;
        }
        long now = Util.getNanos(), perTick = rate.nanosecondsPerTick();
        // the game has already moved the time on by this tick
        long late = now - (server.getNextTickTime() - perTick);
        behind = late;
        serverThread = Thread.currentThread();
        String rush = PACE.tick(now, late, perTick);
        if (rush != null) LOG.warn(rush);
    }

    private static void watch(long limitNanos) {
        for (int reports = 0; reports < MAX_REPORTS; ) {
            try {
                Thread.sleep(1000);
                Thread server = serverThread;
                long late = behind;
                if (server == null || late < limitNanos) continue;
                Tree tree = new Tree();
                for (int i = 0; i < SAMPLES && server == serverThread; i++) {
                    tree.add(server.getStackTrace());
                    Thread.sleep(SAMPLE_MS);
                }
                if (server != serverThread) continue;
                reports++;
                LOG.warn("The server is {} ms behind. What it was busy with, in {} samples over {} s:{}", late / 1_000_000, tree.total(),
                        SAMPLES * SAMPLE_MS / 1000, tree.text());
                Thread.sleep(60_000);
            } catch (InterruptedException e) {
                return;
            } catch (Throwable t) {
                LOG.debug("Server lag watch failed", t); // never let the diagnostic take anything down
            }
        }
    }

    /** Notices 100 ticks that ran in less than half their time. */
    static final class Pace {
        static final int TICKS = 100;
        private final long[] at = new long[TICKS], late = new long[TICKS];
        private int count, reports;
        private boolean told;

        void reset() {
            count = 0;
            told = false;
        }

        /** The line for the log, or null. One rush is told once. */
        String tick(long now, long behind, long perTick) {
            int slot = count % TICKS;
            long took = now - at[slot], was = late[slot];
            at[slot] = now;
            late[slot] = behind;
            if (count++ < TICKS) return null;
            if (took * 2 >= perTick * TICKS) {
                told = false;
                return null;
            }
            if (told || reports >= MAX_REPORTS) return null;
            told = true;
            reports++;
            return String.format(Locale.ROOT, "The server caught up: %d ticks, %.1f s of game time, ran in %.1f s (it was %.1f s behind). "
                    + "What is counted in ticks was over that much sooner for the player.", TICKS, perTick * TICKS / 1e9, took / 1e9, was / 1e9);
        }
    }

    /** Samples merged from the thread's first call down, so that many different stacks still show where the time goes. */
    static final class Tree {
        private static final int MAX_LINES = 40;
        /** Percent of all samples a method needs to be named. */
        private static final int MIN_SHARE = 5;

        private static final class Node {
            final Map<String, Node> calls = new HashMap<>();
            int count;
        }

        private final Node root = new Node();

        int total() {
            return root.count;
        }

        void add(StackTraceElement[] stack) {
            if (stack.length == 0) return;
            Node n = root;
            n.count++;
            for (int i = stack.length - 1; i >= 0; i--) {
                n = n.calls.computeIfAbsent(stack[i].getClassName() + "." + stack[i].getMethodName(), k -> new Node());
                n.count++;
            }
        }

        String text() {
            StringBuilder out = new StringBuilder();
            print(out, root, 1, new int[]{MAX_LINES});
            return out.toString();
        }

        private void print(StringBuilder out, Node node, int depth, int[] lines) {
            List<Map.Entry<String, Node>> calls = new ArrayList<>(node.calls.entrySet());
            calls.sort((a, b) -> b.getValue().count != a.getValue().count ? b.getValue().count - a.getValue().count : a.getKey().compareTo(b.getKey()));
            for (var call : calls) {
                Node n = call.getValue();
                if (n.count * 100 < root.count * MIN_SHARE) return;
                String name = call.getKey();
                // a chain in which nearly every sample goes on to the same call is one line, its last method
                for (Map.Entry<String, Node> next; (next = only(n)) != null; n = next.getValue()) name = next.getKey();
                if (lines[0]-- <= 0) return;
                out.append("\n    ").append("  ".repeat(Math.min(depth, 20))).append(call.getValue().count * 100 / root.count).append("% ").append(name);
                print(out, n, depth + 1, lines);
            }
        }

        private static Map.Entry<String, Node> only(Node n) {
            for (var c : n.calls.entrySet()) if (c.getValue().count * 10 >= n.count * 9) return c;
            return null;
        }
    }
}
