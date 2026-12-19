package org.kylepitcock.legacyconnector.core;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * A dedicated server whose start failed ends its process. Vanilla's {@code net.minecraft.server.Main} logs a failed start (data packs that do
 * not load, an exception while the server is created) and returns from {@code main} without calling {@code System.exit}: the JVM then ends only
 * when no non-daemon thread is left. A mod that made a plain executor while loading (its worker threads are not daemons) keeps such a process
 * alive at no CPU, forever. The legacy servers ended through FML's {@code System.exit}; here {@code main} returning before a server was spun up
 * exits with status 1, and {@link ExitWatchdog} halts it if a shutdown hook then does not return.
 */
public final class ServerStartGuard {
    private static final Logger LOG = LoggerFactory.getLogger("LegacyConnector/Exit");
    private static volatile boolean spun;

    private ServerStartGuard() {}

    /** {@code MinecraftServer.spin}: the server thread is being started. */
    public static void spinning() {
        spun = true;
    }

    /** {@code Main.main} returned. */
    public static void mainReturned() {
        if (!shouldExit(spun)) return;
        LOG.error("Legacy Connector: the dedicated server did not start (see the errors above); ending the process, which non-daemon threads of a mod would keep alive");
        System.exit(1);
    }

    /** Whether a return from {@code main} means a failed start. */
    static boolean shouldExit(boolean serverSpun) {
        return !serverSpun && org.kylepitcock.legacyconnector.core.flags.Flags.EXIT_GRACE_SECONDS.getInt(20) > 0;
    }
}
