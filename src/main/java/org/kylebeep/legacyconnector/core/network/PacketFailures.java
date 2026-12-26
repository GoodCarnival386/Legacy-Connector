package org.kylebeep.legacyconnector.core.network;

import java.lang.ref.WeakReference;
import org.kylebeep.legacyconnector.core.degraded.Degraded;
import org.kylebeep.legacyconnector.core.degraded.DegradedOwners;
import org.kylebeep.legacyconnector.core.degraded.Ledgers;
import org.kylebeep.legacyconnector.core.problems.LegacyProblems;

/**
 * A mod's packet that could not be written, read or handled. The player only sees what the packet should have brought missing (a machine's screen, a tool's
 * modifiers), or a disconnect that names no mod, so each such failure says once which mod, packet and cause it was: one line in the log, a runtime problem
 * in the report, and a count in the diagnostics summary ({@code packet_failed}).
 */
public final class PacketFailures {
    /** What was being done with the packet. */
    public enum Step {
        WRITE("written"), READ("read"), HANDLE("handled");

        private final String done;

        Step(String done) {
            this.done = done;
        }
    }

    /** The failure this thread reported last: the same one passes several steps on its way up. */
    private static final ThreadLocal<Reported> LAST = new ThreadLocal<>();

    private record Reported(WeakReference<Throwable> failure, boolean first) {}

    private static final int MAX_CAUSE = 300;

    private PacketFailures() {}

    /**
     * Reports a failure; never throws. {@code mod}: the packet's mod, or null for the one whose jar holds {@code packet}, or whose code is on the stack. {@code packet}: the message's (or its
     * handler's) class, or null when the channel is all that is known. True the first time this packet fails this way (the caller may log the stack).
     */
    public static boolean failed(Step step, String mod, Class<?> packet, String channel, Throwable t) {
        try {
            Reported last = LAST.get();
            if (last != null && last.failure.get() == t) return last.first;
            String owner = mod != null ? mod : packet != null ? DegradedOwners.of(packet) : Ledgers.ownerOfThrowable(t);
            String name = (packet == null ? "a packet" : packet.getName()) + " on channel " + PeerNames.shown(channel);
            Throwable root = root(t);
            String key = name + " " + step + " " + root.getClass().getName();
            boolean first = Degraded.count(Degraded.Category.PACKET_FAILED, owner, key) == 0;
            String text = name + " could not be " + step.done + side() + ": " + cause(root);
            LAST.set(new Reported(new WeakReference<>(t), first));
            Degraded.thrown(Degraded.Category.PACKET_FAILED, owner, key, text, root);
            if (first) LegacyProblems.record(LegacyProblems.Kind.RUNTIME_ERROR, owner, "packet " + name, "not " + step.done + side() + ": " + cause(root));
            return first;
        } catch (RuntimeException | LinkageError ignored) {
            return true; // reporting never breaks the caller, and what cannot be counted is logged by it
        }
    }

    private static Throwable root(Throwable t) {
        Throwable at = t;
        for (int i = 0; i < 8 && at.getCause() != null && at.getCause() != at; i++) at = at.getCause();
        return at;
    }

    /** The exception, without line breaks and control characters (its text may come from the other side), and where it was thrown. */
    private static String cause(Throwable t) {
        String text = String.valueOf(t);
        if (text.length() > MAX_CAUSE) text = text.substring(0, MAX_CAUSE) + "...";
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) out.append(Character.isISOControl(text.charAt(i)) || text.charAt(i) == '\u00a7' ? ' ' : text.charAt(i));
        StackTraceElement[] at = t.getStackTrace();
        if (at.length > 0) out.append(" at ").append(at[0].getClassName()).append('.').append(at[0].getMethodName()).append(':').append(at[0].getLineNumber());
        return out.toString();
    }

    /** The side by the thread's name: packets are read on netty's threads, which belong to no level. */
    private static String side() {
        String thread = Thread.currentThread().getName();
        if (thread.startsWith("Server thread") || thread.contains("Server IO") || thread.contains("Epoll Server")) return " on the server";
        return thread.startsWith("Render thread") || thread.contains("Client IO") ? " on the client" : "";
    }
}
