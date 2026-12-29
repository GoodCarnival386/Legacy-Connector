package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.appender.AsyncAppender;
import org.apache.logging.log4j.core.appender.FileAppender;
import org.apache.logging.log4j.core.config.AppenderRef;
import org.apache.logging.log4j.core.config.DefaultConfiguration;
import org.apache.logging.log4j.core.config.Property;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The setting log.console: a console leaves out the layer's lines, the log file has them all. */
class ConsoleLinesTest {
    @TempDir
    Path folder;

    private static final class Console extends AbstractAppender {
        final List<String> lines = new java.util.concurrent.CopyOnWriteArrayList<>();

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

    @Test
    void everyNameTheLayerLogsUnder() {
        for (String ours : new String[] {"LegacyConnector", "LegacyConnector/Events", "Legacy Connector", "Legacy Connector/Addons", "legacyconnector",
                "legacyconnector.v1_7_10.net.minecraft.world.World", "org.kylebeep.legacyconnector.core.LegacyConfig"}) {
            assertTrue(ConsoleLines.ours(ours), ours);
        }
        for (String other : new String[] {null, "", "LegacyConnectorAddon", "legacyconnector_addon", "Legacy", "net.minecraft.server.MinecraftServer"}) {
            assertFalse(ConsoleLines.ours(other), other);
        }
    }

    @Test
    void aFileBehindAPassingAppenderKeepsEveryLine() throws Exception {
        Path log = folder.resolve("async.log");
        LoggerContext context = new LoggerContext("async");
        Console console = new Console();
        try {
            context.start(new DefaultConfiguration());
            var config = context.getConfiguration();
            var file = FileAppender.newBuilder().setName("File").withFileName(log.toString()).setConfiguration(config).build();
            for (var appender : List.of(console, file)) {
                appender.start();
                config.addAppender(appender);
            }
            var async = AsyncAppender.newBuilder().setName("Async").setConfiguration(config)
                    .setAppenderRefs(new AppenderRef[] {AppenderRef.createAppenderRef("Console", null, null), AppenderRef.createAppenderRef("File", null, null)}).build();
            async.start();
            config.addAppender(async);
            config.getRootLogger().setLevel(Level.INFO);
            config.getRootLogger().addAppender(async, null, null);
            ConsoleLines.install(context, "none", true);
            context.updateLoggers();
            for (int i = 0; i < 50; i++) context.getLogger("LegacyConnector").error("line {}", i);
        } finally {
            context.stop();
        }
        assertEquals(List.of(), console.lines);
        assertEquals(50, Files.readString(log).lines().count());
    }

    @Test
    void theNoticeIsAsImportantAsTheLinesItStandsFor() throws Exception {
        LoggerContext context = new LoggerContext("notice");
        Console console = new Console();
        try {
            context.start(new DefaultConfiguration());
            console.start();
            context.getConfiguration().addAppender(console);
            context.getConfiguration().getRootLogger().setLevel(Level.INFO);
            context.getConfiguration().getRootLogger().addAppender(console, null, null);
            ConsoleLines.install(context, "warnings", true);
            context.updateLoggers();
            for (int i = 0; i < 50; i++) context.getLogger("LegacyConnector/Events").warn("line {}", i);
            for (int tries = 0; console.lines.size() <= RepeatedLines.A_MINUTE && tries < 100; tries++) Thread.sleep(50);
        } finally {
            context.stop();
        }
        assertEquals(RepeatedLines.A_MINUTE + 1, console.lines.size());
        assertTrue(console.lines.stream().anyMatch(line -> line.contains("the log file has all")), "the notice is shown where only warnings are");
    }
}
