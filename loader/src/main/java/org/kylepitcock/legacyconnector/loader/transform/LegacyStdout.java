package org.kylepitcock.legacyconnector.loader.transform;

import java.io.ByteArrayOutputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * {@code System.out} and {@code System.err} as log lines while legacy coremods run. FML 1.7.10/1.12.2 did the same from launch
 * (TracingPrintStream), so legacy coremods print freely: ASM handlers list what they patched, dependency loaders and agents report
 * progress. Here they run in the loader phase, before Minecraft's bootstrap wraps the streams, and their raw text landed between the
 * structured log events a launcher reads from the console (Prism's log view stopped showing the game log). Each complete line becomes
 * an event of the {@code STDOUT} / {@code STDERR} logger instead. Minecraft's bootstrap replaces both streams later as usual.
 *
 * <p>A logger that writes to the console stream it found at configuration time writes to the original stream; one configured after
 * this (writing to the wrapper) is caught by the re-entrancy guard, which passes its bytes straight to the original stream.
 */
final class LegacyStdout {
    private static boolean installed;

    private LegacyStdout() {}

    static synchronized void install() {
        if (installed) return;
        installed = true;
        try {
            Logger out = LogManager.getLogger("STDOUT");
            Logger err = LogManager.getLogger("STDERR");
            System.setOut(new PrintStream(new LineLogger(System.out, out, false), true, StandardCharsets.UTF_8));
            System.setErr(new PrintStream(new LineLogger(System.err, err, true), true, StandardCharsets.UTF_8));
        } catch (RuntimeException | LinkageError e) {
            // no log4j: the streams stay as they are
        }
    }

    /** Collects bytes into lines and logs each complete line; passes everything through while a log call of this thread is under way. */
    private static final class LineLogger extends OutputStream {
        private static final ThreadLocal<boolean[]> LOGGING = ThreadLocal.withInitial(() -> new boolean[1]);
        private final PrintStream original;
        private final Logger logger;
        private final boolean error;
        private final ThreadLocal<ByteArrayOutputStream> line = ThreadLocal.withInitial(ByteArrayOutputStream::new);

        LineLogger(PrintStream original, Logger logger, boolean error) {
            this.original = original;
            this.logger = logger;
            this.error = error;
        }

        @Override
        public void write(int b) {
            if (LOGGING.get()[0]) {
                original.write(b);
                return;
            }
            if (b == '\n') {
                flushLine();
                return;
            }
            line.get().write(b);
        }

        @Override
        public void write(byte[] b, int off, int len) {
            if (LOGGING.get()[0]) {
                original.write(b, off, len);
                return;
            }
            for (int i = off; i < off + len; i++) write(b[i]);
        }

        private void flushLine() {
            ByteArrayOutputStream buffer = line.get();
            String text = buffer.toString(StandardCharsets.UTF_8);
            buffer.reset();
            if (text.endsWith("\r")) text = text.substring(0, text.length() - 1);
            boolean[] busy = LOGGING.get();
            busy[0] = true;
            try {
                if (error) logger.error(text);
                else logger.info(text);
            } catch (RuntimeException | LinkageError e) {
                original.println(text);
            } finally {
                busy[0] = false;
            }
        }

        @Override
        public void flush() {
            if (LOGGING.get()[0]) original.flush();
        }
    }
}
