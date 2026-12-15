package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.Filter;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.filter.AbstractFilter;

/**
 * Ties an error that escapes from translated 1.20.1 code to its mod (C10: a server-wide stop that names no mod). A log filter on the root logger sees every
 * ERROR/FATAL event with a throwable (loading failures, "Failed to start the minecraft server", handler exceptions); when the stack or its causes pass through
 * a translated mod's module it logs one line naming the mod, the phase and, for a soft-link or missing-symbol error, the symbol, and (for a FATAL error or one
 * during loading or server start) marks the mod for the next launch's quarantine. It never swallows or alters the event.
 */
public final class FailureAttribution1201 extends AbstractFilter {
    private static final org.slf4j.Logger LOG = org.slf4j.LoggerFactory.getLogger("LegacyConnector/Attribution");
    private static final Set<String> REPORTED = ConcurrentHashMap.newKeySet();
    private static volatile String phase = "loading";
    private static volatile boolean installed;

    private FailureAttribution1201() {
        super(Filter.Result.NEUTRAL, Filter.Result.NEUTRAL);
    }

    public static void install(net.neoforged.bus.api.IEventBus modBus) {
        if (installed) return;
        installed = true;
        try {
            if (LogManager.getContext(false) instanceof LoggerContext ctx) {
                ctx.getConfiguration().getRootLogger().addFilter(new FailureAttribution1201());
                ctx.updateLoggers();
            }
        } catch (RuntimeException | LinkageError e) {
            LOG.debug("failure attribution not installed", e);
        }
        modBus.addListener(net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent.class, e -> phase = "server start");
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.server.ServerStartedEvent.class, e -> phase = "running");
    }

    public static String phase() {
        return phase;
    }

    /** Tests and boundary code: the phase name used in messages. */
    public static void setPhase(String p) {
        phase = p;
    }

    @Override
    public Filter.Result filter(LogEvent event) {
        try {
            Throwable t = event.getThrown();
            if (t == null || !event.getLevel().isMoreSpecificThan(Level.ERROR)) return Filter.Result.NEUTRAL;
            if (event.getLoggerName() != null && event.getLoggerName().startsWith("LegacyConnector/Attribution")) return Filter.Result.NEUTRAL;
            attribute(t, event.getLevel().equals(Level.FATAL), String.valueOf(event.getMessage().getFormattedMessage()));
        } catch (RuntimeException | LinkageError ignored) {
            // a logging hook never fails the log call
        }
        return Filter.Result.NEUTRAL;
    }

    /** Names the mod behind {@code t}; returns it (null when no translated mod is on the stack). */
    public static String attribute(Throwable t, boolean fatal, String context) {
        String mod = ModOwners1201.of(t);
        if (mod == null) return null;
        String clientOnly = org.kylepitcock.legacyconnector.core.Quarantine.clientOnlyReason(t);
        if (clientOnly != null && !phase.equals("running")) {
            if (REPORTED.add(mod + "|" + clientOnly)) {
                LOG.warn("Legacy 1.20.1 mod '{}' is a client-only mod ({}); a dedicated server leaves it out from the next launch.", mod,
                        clientOnly.substring(org.kylepitcock.legacyconnector.core.Quarantine.CLIENT_ONLY.length()));
                org.kylepitcock.legacyconnector.core.Quarantine.mark(mod, clientOnly);
            }
            return mod;
        }
        String detail = describe(t);
        String key = mod + "|" + detail;
        if (REPORTED.add(key)) {
            LOG.error("Legacy 1.20.1 mod '{}' caused an error during {}: {} ({}). If it keeps failing, remove this mod or install what it needs; "
                    + "Legacy Connector will leave it out on the next launch when the start fails.", mod, phase, detail, shorten(context));
            org.kylepitcock.legacyconnector.core.problems.LegacyProblems.record(org.kylepitcock.legacyconnector.core.problems.LegacyProblems.Kind.LOAD_FAILURE,
                    mod, detail, "during " + phase + "; remove this mod, or install the library it needs; see latest.log");
            boolean marks = fatal || !phase.equals("running") && context != null && (context.contains("Failed to start") || context.contains("Exception loading"));
            if (marks) org.kylepitcock.legacyconnector.core.Quarantine.mark(mod, detail);
        }
        return mod;
    }

    /** "SoftLinkException: member" / "NoClassDefFoundError: missing class" / the innermost message. */
    static String describe(Throwable t) {
        Throwable c = t;
        Throwable soft = null;
        for (int i = 0; c != null && i < 16; i++, c = c.getCause() == c ? null : c.getCause()) {
            if (c instanceof SoftLinkException) soft = c;
        }
        if (soft instanceof SoftLinkException s) return "uses missing " + s.symbol();
        Throwable root = t;
        while (root.getCause() != null && root.getCause() != root) root = root.getCause();
        String msg = root.getMessage() == null ? "" : root.getMessage().replaceAll("\\s+", " ").trim();
        if (root instanceof NoClassDefFoundError || root instanceof ClassNotFoundException) return "missing class " + msg.replace('/', '.');
        if (root instanceof NoSuchMethodError || root instanceof NoSuchFieldError || root instanceof AbstractMethodError || root instanceof IncompatibleClassChangeError)
            return "missing member " + msg.replace('/', '.');
        return root.getClass().getSimpleName() + (msg.isEmpty() ? "" : ": " + shorten(msg));
    }

    private static String shorten(String s) {
        if (s == null) return "";
        s = s.replaceAll("\\s+", " ").trim();
        return s.length() > 160 ? s.substring(0, 160) + "..." : s;
    }
}
