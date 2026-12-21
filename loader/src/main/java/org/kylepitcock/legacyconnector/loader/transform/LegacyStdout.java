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
 * <p>A log4j appender always writes to the original stream. One configured before this holds that stream already. One configured
 * after it (log4j's configuration started again, or a second logger context, picks up {@code System.out} as it is then: this
 * wrapper) is recognised by its caller and passed straight through. Logging its output again would send every event back into the
 * same appender, which log4j drops as a recursive call: from then on the console, and a launcher's log view, showed only the
 * STDOUT and STDERR lines. Lines this wrapper logs itself pass through by the re-entrancy guard.
 *
 * <p>A finished line is logged after the stream's own lock is released, never inside it. A console appender holds its own lock
 * while it writes to this stream (TerminalConsoleAppender's class monitor), so logging under the stream's lock took the two locks in
 * the opposite order: a thread printing and a thread logging at the same time (parallel mod construction) hung the game for good
 * (KyleBeep/Legacy-Connector#698).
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
            System.setOut(wrap(System.out, out, false));
            System.setErr(wrap(System.err, err, true));
        } catch (RuntimeException | LinkageError e) {
            // no log4j: the streams stay as they are
        }
    }

    /** A stream that logs each complete line to {@code logger} and writes appender output straight to {@code original}. */
    static PrintStream wrap(PrintStream original, Logger logger, boolean error) {
        return new LoggingStream(new LineLogger(original, logger, error));
    }

    /**
     * Every write and print goes through the stream as before (a subclass of PrintStream locks on itself); the lines it finished are
     * logged once this thread no longer holds that lock (the outermost call, when the caller synchronized on the stream itself).
     */
    private static final class LoggingStream extends PrintStream {
        private final LineLogger lines;

        LoggingStream(LineLogger lines) {
            super(lines, true, StandardCharsets.UTF_8);
            this.lines = lines;
        }

        private void logLines() {
            if (!Thread.holdsLock(this)) lines.logPending();
        }

        @Override public void write(int b) { super.write(b); logLines(); }
        @Override public void write(byte[] buf, int off, int len) { super.write(buf, off, len); logLines(); }
        @Override public void write(byte[] buf) throws java.io.IOException { super.write(buf); logLines(); }
        @Override public void writeBytes(byte[] buf) { super.writeBytes(buf); logLines(); }
        @Override public void print(boolean b) { super.print(b); logLines(); }
        @Override public void print(char c) { super.print(c); logLines(); }
        @Override public void print(int i) { super.print(i); logLines(); }
        @Override public void print(long l) { super.print(l); logLines(); }
        @Override public void print(float f) { super.print(f); logLines(); }
        @Override public void print(double d) { super.print(d); logLines(); }
        @Override public void print(char[] s) { super.print(s); logLines(); }
        @Override public void print(String s) { super.print(s); logLines(); }
        @Override public void print(Object obj) { super.print(obj); logLines(); }
        @Override public void println() { super.println(); logLines(); }
        @Override public void println(boolean x) { super.println(x); logLines(); }
        @Override public void println(char x) { super.println(x); logLines(); }
        @Override public void println(int x) { super.println(x); logLines(); }
        @Override public void println(long x) { super.println(x); logLines(); }
        @Override public void println(float x) { super.println(x); logLines(); }
        @Override public void println(double x) { super.println(x); logLines(); }
        @Override public void println(char[] x) { super.println(x); logLines(); }
        @Override public void println(String x) { super.println(x); logLines(); }
        @Override public void println(Object x) { super.println(x); logLines(); }

        @Override
        public PrintStream format(String format, Object... args) {
            super.format(format, args);
            logLines();
            return this;
        }

        @Override
        public PrintStream format(java.util.Locale l, String format, Object... args) {
            super.format(l, format, args);
            logLines();
            return this;
        }

        @Override
        public PrintStream append(CharSequence csq) {
            super.append(csq);
            logLines();
            return this;
        }

        @Override
        public PrintStream append(CharSequence csq, int start, int end) {
            super.append(csq, start, end);
            logLines();
            return this;
        }

        @Override
        public PrintStream append(char c) {
            super.append(c);
            logLines();
            return this;
        }

        @Override
        public void flush() {
            super.flush();
            logLines();
        }
    }

    /** Collects bytes into lines and logs each complete line; passes everything through while a log call of this thread is under way. */
    private static final class LineLogger extends OutputStream {
        private static final ThreadLocal<boolean[]> LOGGING = ThreadLocal.withInitial(() -> new boolean[1]);
        private static final StackWalker WALKER = StackWalker.getInstance();
        /** Every appender call (console, terminal, file; also on an async appender's thread) goes through this class. */
        private static final String APPENDER_CALL = "org.apache.logging.log4j.core.config.AppenderControl";
        private final PrintStream original;
        private final Logger logger;
        private final boolean error;
        private final ThreadLocal<ByteArrayOutputStream> line = ThreadLocal.withInitial(ByteArrayOutputStream::new);
        /** Lines this thread finished inside the stream's lock, logged once it is released. */
        private final ThreadLocal<java.util.ArrayDeque<String>> pending = ThreadLocal.withInitial(java.util.ArrayDeque::new);

        LineLogger(PrintStream original, Logger logger, boolean error) {
            this.original = original;
            this.logger = logger;
            this.error = error;
        }

        @Override
        public void write(int b) {
            if (LOGGING.get()[0] || (line.get().size() == 0 && fromAppender())) {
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
            if (LOGGING.get()[0] || fromAppender()) {
                original.write(b, off, len);
                return;
            }
            for (int i = off; i < off + len; i++) write(b[i]);
        }

        /** Whether a log4j appender is writing (one that took this wrapper for the console). */
        private static boolean fromAppender() {
            return WALKER.walk(frames -> frames.limit(48).anyMatch(f -> f.getClassName().equals(APPENDER_CALL)));
        }

        private void flushLine() {
            ByteArrayOutputStream buffer = line.get();
            String text = buffer.toString(StandardCharsets.UTF_8);
            buffer.reset();
            if (text.endsWith("\r")) text = text.substring(0, text.length() - 1);
            pending.get().add(text);
        }

        /** Logs the lines this thread finished; called outside the stream's lock. */
        void logPending() {
            java.util.ArrayDeque<String> lines = pending.get();
            if (lines.isEmpty()) return;
            boolean[] busy = LOGGING.get();
            if (busy[0]) return; // a line being logged printed again: the outer call logs the rest
            busy[0] = true;
            try {
                for (String text; (text = lines.poll()) != null; ) {
                    try {
                        if (error) logger.error(text);
                        else logger.info(text);
                    } catch (RuntimeException | LinkageError e) {
                        original.println(text);
                    }
                }
            } finally {
                busy[0] = false;
            }
        }

        @Override
        public void flush() {
            original.flush();
        }
    }
}
