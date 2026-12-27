package org.kylebeep.legacyconnector.loader.tools;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.zip.ZipFile;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;
import org.kylebeep.legacyconnector.loader.LegacyJar;
import org.kylebeep.legacyconnector.loader.LegacyJarInspector;
import org.kylebeep.legacyconnector.loader.transform.CoremodHookDiscovery;
import org.kylebeep.legacyconnector.loader.transform.CoremodHookScan;
import org.kylebeep.legacyconnector.loader.transform.ForgeBinPatches;
import org.kylebeep.legacyconnector.loader.transform.LegacyCoreModTransformers;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodNode;

/**
 * Development tool: which coremods do not find their place in the Minecraft classes the translation shows them. Each jar's coremods are loaded alone, as at a
 * translation, and shown the Forge patched classes of their Minecraft version. Appended to {@code out}, one tab separated line each:
 * <pre>
 * jar    file  mc  transformers  changed classes
 * load   file  what the layer logged while the coremod was loaded (a plugin or transformer that failed)
 * miss   file  class                 the coremod's code names the class as a whole string, and no transformer changed it
 * part   file  class  method         the class was changed, the coremod's code names this method of it too, and it stayed as it was (may only be a call it looks for)
 * throw  file  transformer  reason   the first failure of a transformer
 * log    file  class  line           what the coremod itself said, when it reads like a failure
 * </pre>
 * <pre>CoremodMissReport &lt;client.jar&gt; &lt;forge universal jar&gt; &lt;work dir&gt; &lt;out.tsv&gt; &lt;mod.jar or @list&gt;...</pre>
 * Coremods read Minecraft's and Forge's classes while they load: {@code -Dlegacyconnector.runtimeClasses=<class folder or jar of the runtime>} has to be set.
 * {@code tools/dev/coremod-hooks/rank_misses.py} ranks the result.
 */
public final class CoremodMissReport {
    private static final java.util.regex.Pattern FAILURE = java.util.regex.Pattern.compile(
            "(?i)fail|could ?n.t|could not|unable|not found|missing|cannot|can't|didn.t|did not|no match|error|exception|skipp|abort|unexpected|warn");
    private static final List<String> SAID = new ArrayList<>();
    private static volatile String showing = "-";

    private CoremodMissReport() {}

    public static void main(String[] args) throws Exception {
        Path client = Path.of(args[0]), forgeJar = Path.of(args[1]), work = Path.of(args[2]), out = Path.of(args[3]);
        Files.createDirectories(work);
        List<String> files = new ArrayList<>();
        for (int i = 4; i < args.length; i++) {
            if (args[i].startsWith("@")) files.addAll(Files.readAllLines(Path.of(args[i].substring(1))));
            else files.add(args[i]);
        }
        PrintStream console = System.out;
        listen();
        CoremodHookScan.OldClasses old = null;
        String oldVersion = null;
        long budget = System.nanoTime() + Long.getLong("budgetSeconds", 100_000) * 1_000_000_000L;
        for (String file : files) {
            if (file.isBlank()) continue;
            if (System.nanoTime() > budget) break;
            LegacyJar jar = LegacyJarInspector.inspect(Path.of(file));
            if (jar == null) continue;
            String mc = jar.version.id();
            if (!mc.equals(oldVersion)) {
                // where the game's own scan leaves them; unpacking needs Commons Compress on the class path
                ForgeBinPatches forge = ForgeBinPatches.read(forgeJar, forgeJar.resolveSibling(forgeJar.getFileName().toString().replace("-universal", "-binpatches")));
                if (forge.isEmpty()) throw new IllegalStateException("No patches could be read from " + forgeJar + ": the coremods would look for Forge's code in classes without it");
                old = CoremodHookScan.oldClasses(client, mc, forge);
                oldVersion = mc;
            }
            List<String> lines = new ArrayList<>();
            try {
                report(jar, mc, old, work, lines);
            } catch (Throwable e) {
                lines.add("load\t" + jar.fileName() + "\t" + one(e.toString()));
            }
            Files.write(out, lines, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
            console.println(jar.fileName() + " " + (lines.isEmpty() ? "" : lines.get(0)));
            console.flush();
        }
        System.exit(0); // coremods leave threads behind
    }

    private static void report(LegacyJar jar, String mc, CoremodHookScan.OldClasses old, Path work, List<String> lines) throws Exception {
        take();
        showing = "-";
        Path own = Files.createTempDirectory(work, "jar"); // the class loader of the jar before keeps its files open
        Files.createDirectories(own.resolve("mods")); // plugins look through it (MicdoodleCore)
        var transformers = LegacyCoreModTransformers.load(List.of(jar), own, own, "CLIENT", null, LegacyCoreModTransformers.apiFor(jar.version));
        Set<String> loading = new TreeSet<>();
        for (String said : take()) if (said.contains("Legacy Connector: ") && FAILURE.matcher(said).find()) loading.add(said.substring(said.indexOf("Legacy Connector: ") + 18));
        List<CoremodHookScan.Change> changes = new ArrayList<>();
        Map<String, CoremodHookScan.Change> changed = new TreeMap<>();
        Map<String, Set<String>> changedMethods = new TreeMap<>();
        Map<String, Integer> logged = new LinkedHashMap<>();
        if (!transformers.isEmpty()) {
            changes.addAll(CoremodHookScan.changes(transformers, old, mc, name -> {
                said(logged);
                showing = name;
            }));
            for (CoremodHookScan.Change c : changes) {
                changed.putIfAbsent(c.className(), c);
                var methods = changedMethods.computeIfAbsent(c.className(), k -> new HashSet<>());
                Map<String, List<String>> before = new TreeMap<>();
                for (MethodNode m : c.before().methods) before.put(m.name + m.desc, CoremodHookDiscovery.text(m));
                for (MethodNode m : c.after().methods) if (!CoremodHookDiscovery.text(m).equals(before.get(m.name + m.desc))) methods.add(m.name);
            }
            said(logged);
        }
        String file = jar.fileName();
        lines.add("jar\t" + file + "\t" + mc + "\t" + transformers.names().size() + "\t" + changed.size());
        for (String l : loading) lines.add("load\t" + file + "\t" + one(l));
        if (transformers.isEmpty()) return;
        Set<String> strings = strings(jar.path, transformers.names());
        Map<String, ClassNode> classes = new TreeMap<>();
        for (var e : old.classes().entrySet()) {
            String name = old.srg().map(e.getKey());
            if (!strings.contains(name.replace('/', '.'))) continue;
            if (!changed.containsKey(name)) lines.add("miss\t" + file + "\t" + name);
            else classes.put(name, changed.get(name).before());
        }
        for (var e : classes.entrySet()) {
            Set<String> seen = new HashSet<>();
            for (MethodNode m : e.getValue().methods) {
                if (m.name.startsWith("func_") && strings.contains(m.name) && !changedMethods.get(e.getKey()).contains(m.name) && seen.add(m.name)) lines.add("part\t" + file + "\t" + e.getKey() + "\t" + m.name);
            }
        }
        // an exception under a name the transformer did not expect, about a class it patched under the other one, is no miss
        Set<String> patched = new HashSet<>();
        changes.forEach(c -> patched.add(c.transformer() + " on " + c.className().replace('/', '.')));
        transformers.scanFailures().forEach((name, reason) -> {
            if (!patched.contains(name + reason.substring(Math.max(0, reason.lastIndexOf(" on "))))) lines.add("throw\t" + file + "\t" + name + "\t" + one(reason));
        });
        logged.forEach((l, n) -> lines.add("log\t" + file + "\t" + l + "\t" + n));
    }

    /** The whole strings in the code of the transformers' packages: a class name with dots is what a transformer compares its class with. */
    private static Set<String> strings(Path jar, java.util.Collection<String> transformers) throws Exception {
        Set<String> packages = new HashSet<>();
        for (String t : transformers) packages.add(t.contains(".") ? t.substring(0, t.lastIndexOf('.') + 1).replace('.', '/') : "");
        Set<String> out = new HashSet<>();
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            for (var e : java.util.Collections.list(zip.entries())) {
                if (!e.getName().endsWith(".class") || packages.stream().noneMatch(p -> p.isEmpty() ? !e.getName().contains("/") : e.getName().startsWith(p))) continue;
                try (InputStream in = zip.getInputStream(e)) {
                    new ClassReader(in.readAllBytes()).accept(new ClassVisitor(Opcodes.ASM9) {
                        @Override
                        public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                            return new MethodVisitor(Opcodes.ASM9) {
                                @Override
                                public void visitLdcInsn(Object value) {
                                    if (value instanceof String s) out.add(s);
                                }
                            };
                        }
                    }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
                } catch (RuntimeException broken) {
                    // not a class this ASM reads
                }
            }
        }
        return out;
    }

    private static void said(Map<String, Integer> logged) {
        for (String l : take()) if (!l.contains("Legacy Connector: ") && FAILURE.matcher(l).find()) logged.merge(showing + "\t" + one(l), 1, Integer::sum);
    }

    private static String one(String s) {
        s = s.strip().replaceAll("[\\t\\r\\n]+", " ");
        return s.length() > 300 ? s.substring(0, 300) : s;
    }

    private static List<String> take() {
        synchronized (SAID) {
            List<String> out = new ArrayList<>(SAID);
            SAID.clear();
            return out;
        }
    }

    private static void listen() {
        var appender = new AbstractAppender("coremod-miss-report", null, null, true, Property.EMPTY_ARRAY) {
            @Override
            public void append(LogEvent event) {
                String thrown = event.getThrown() == null ? "" : " " + event.getThrown();
                synchronized (SAID) {
                    SAID.add(event.getMessage().getFormattedMessage() + thrown);
                }
            }
        };
        appender.start();
        if (LogManager.getContext(false) instanceof LoggerContext ctx) {
            var root = ctx.getConfiguration().getRootLogger();
            new ArrayList<>(root.getAppenders().keySet()).forEach(root::removeAppender);
            root.addAppender(appender, null, null);
            root.setLevel(org.apache.logging.log4j.Level.INFO);
            ctx.updateLoggers();
        }
        var stream = new PrintStream(new ByteArrayOutputStream() {
            @Override
            public synchronized void flush() {
                String text = toString(StandardCharsets.UTF_8);
                int end = text.lastIndexOf('\n');
                if (end < 0) return;
                reset();
                writeBytes(text.substring(end + 1).getBytes(StandardCharsets.UTF_8));
                synchronized (SAID) {
                    for (String l : text.substring(0, end).split("\n")) if (!l.isBlank() && !l.startsWith("\tat ")) SAID.add(l);
                }
            }
        }, true, StandardCharsets.UTF_8);
        System.setOut(stream);
        System.setErr(stream);
    }
}
