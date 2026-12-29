package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.appender.FileAppender;
import org.apache.logging.log4j.core.config.DefaultConfiguration;
import org.apache.logging.log4j.core.config.Property;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The setting log.console: a console leaves out the layer's lines, the log file has them all. */
class ConsoleLinesTest {
    @TempDir
    Path folder;

    private static final class Console extends AbstractAppender {
        final List<String> lines = new ArrayList<>();

        Console() {
            super("Console", null, null, false, Property.EMPTY_ARRAY);
        }

        @Override
        public void append(LogEvent event) {
            lines.add(event.getMessage().getFormattedMessage());
        }
    }

    /** The lines the console got; the default configuration has a console of its own beside it. */
    private List<String> console(String setting, int consoles) throws Exception {
        Path log = folder.resolve(setting + ".log");
        LoggerContext context = new LoggerContext(setting);
        Console console = new Console();
        var file = FileAppender.newBuilder().setName("File").withFileName(log.toString()).setConfiguration(context.getConfiguration()).build();
        try {
            context.start(new DefaultConfiguration());
            var root = context.getConfiguration().getRootLogger();
            root.setLevel(Level.INFO);
            for (var appender : List.of(console, file)) {
                appender.start();
                context.getConfiguration().addAppender(appender);
                root.addAppender(appender, null, null);
            }
            assertEquals(consoles, ConsoleLines.install(context, setting, false));
            context.updateLoggers();
            context.getLogger("LegacyConnector/Events").info("info");
            context.getLogger("LegacyConnector").warn("warning");
            context.getLogger("LegacyConnector/Mods").error("error");
            context.getLogger("LegacyConnectorAddon").info("another mod");
        } finally {
            context.stop();
        }
        assertEquals(4, Files.readString(log).lines().count(), "the file has every line");
        return console.lines;
    }

    @Test
    void aConsoleShowsWhatTheSettingNames() throws Exception {
        assertEquals(List.of("info", "warning", "error", "another mod"), console("all", 0));
        assertEquals(List.of("warning", "error", "another mod"), console("warnings", 2));
        assertEquals(List.of("error", "another mod"), console("errors", 2));
        assertEquals(List.of("another mod"), console("none", 2));
        assertEquals(List.of("info", "warning", "error", "another mod"), console("quiet", 0));
        assertNull(ConsoleLines.least("quiet"));
    }
}
