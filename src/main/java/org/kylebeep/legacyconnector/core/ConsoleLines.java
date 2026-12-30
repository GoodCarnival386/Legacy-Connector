package org.kylebeep.legacyconnector.core;

import java.util.Locale;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.Appender;
import org.apache.logging.log4j.core.Filter;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.filter.AbstractFilter;
import org.apache.logging.log4j.core.filter.AbstractFilterable;

/**
 * The setting {@code log.console}: how much of the layer's own output a console shows (the terminal, a server's window, the terminal of a server
 * fork). Lines that repeat are limited ({@link RepeatedLines}). Log files are left complete, since a bug report needs them.
 */
final class ConsoleLines extends AbstractFilter {
    private final LoggerContext context;
    private final Level least;
    /** Null in a development build: its test tools read the console. */
    private final RepeatedLines repeated;

    private ConsoleLines(LoggerContext context, Level least, RepeatedLines repeated) {
        super(Filter.Result.NEUTRAL, Filter.Result.NEUTRAL);
        this.context = context;
        this.least = least;
        this.repeated = repeated;
    }

    /** The least important level still shown; null when the setting names none. */
    static Level least(String setting) {
        return switch (setting.trim().toLowerCase(Locale.ROOT)) {
            case "all" -> Level.ALL;
            case "warnings" -> Level.WARN;
            case "errors" -> Level.ERROR;
            case "none" -> Level.OFF;
            default -> null;
        };
    }

    /** The layer writes under both spellings of its name, alone or with a part after a slash, and under the names of its classes. */
    static boolean ours(String logger) {
        if (logger == null) return false;
        int slash = logger.indexOf('/');
        String name = slash < 0 ? logger : logger.substring(0, slash);
        return name.equals("LegacyConnector") || name.equals("Legacy Connector") || name.equals("legacyconnector")
                || name.startsWith("legacyconnector.") || name.startsWith("org.kylebeep.legacyconnector.");
    }

    /** Whether an appender writes a file, or hands its lines to other appenders, a file among them: those are asked one by one. */
    static boolean file(Appender appender) {
        String type = appender.getClass().getSimpleName();
        return type.contains("File") || PASSING_ON.contains(type);
    }

    private static final java.util.Set<String> PASSING_ON = java.util.Set.of("AsyncAppender", "RewriteAppender", "RoutingAppender", "FailoverAppender");

    /** Adds the filter to every console; answers how many there are. */
    static int install(LoggerContext context, String setting, boolean limit) {
        Level least = least(setting);
        if (least == null) {
            org.slf4j.LoggerFactory.getLogger("LegacyConnector").warn("log.console: '{}' is not all, warnings, errors or none; using all", setting);
            least = Level.ALL;
        }
        if (least == Level.ALL && !limit) return 0;
        java.util.Set<String> told = RepeatedLines.nobodyTold();
        int consoles = 0;
        for (Appender appender : context.getConfiguration().getAppenders().values()) {
            if (file(appender) || !(appender instanceof AbstractFilterable filterable)) continue;
            filterable.addFilter(new ConsoleLines(context, least, limit ? new RepeatedLines(told) : null));
            consoles++;
        }
        return consoles;
    }

    @Override
    public Filter.Result filter(LogEvent event) {
        if (!ours(event.getLoggerName())) return Filter.Result.NEUTRAL;
        if (!event.getLevel().isMoreSpecificThan(least)) return Filter.Result.DENY;
        if (repeated == null) return Filter.Result.NEUTRAL;
        String format = event.getMessage().getFormat();
        if (format == null) format = event.getMessage().getFormattedMessage();
        return switch (repeated.ask(event.getLoggerName(), format, System.currentTimeMillis())) {
            case SHOW -> Filter.Result.NEUTRAL;
            case HIDE -> Filter.Result.DENY;
            case SHOW_LAST -> {
                // not from here: this line is still being written
                String text = event.getMessage().getFormattedMessage(), logger = event.getLoggerName();
                Level level = event.getLevel(); // a notice less important than the lines would be hidden where only warnings are shown
                java.util.concurrent.CompletableFuture.runAsync(() -> context.getLogger("LegacyConnector").log(level,
                        "{} lines like this in a minute; the console leaves out more of them, the log file has all: [{}] {}", RepeatedLines.A_MINUTE, logger, text));
                yield Filter.Result.NEUTRAL;
            }
        };
    }
}
